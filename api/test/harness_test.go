// Package test sends HTTP requests to the real API, as the phones do, with a real PostgreSQL database.
package test

import (
	"bytes"
	"context"
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/rand"
	"encoding/json"
	"fmt"
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"os"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/getkin/kin-openapi/openapi3"
	"github.com/getkin/kin-openapi/openapi3filter"
	"github.com/getkin/kin-openapi/routers"
	"github.com/getkin/kin-openapi/routers/gorillamux"
	"github.com/go-jose/go-jose/v4"
	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/adapters/database"
	"ourhome.app/api/internal/adapters/httpapi"
	changespostgres "ourhome.app/api/internal/changes/postgres"
)

const issuer = "https://identity.test"

var (
	address    string
	pool       *pgxpool.Pool
	contract   routers.Router
	signingKey *ecdsa.PrivateKey
	logs       = &lockedBuffer{}
)

func TestMain(m *testing.M) {
	code, err := runWithAPI(m)
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		code = 1
	}
	os.Exit(code)
}

// runWithAPI gives the tests one API and one new database. Each test makes its own homes, so they run together.
func runWithAPI(m *testing.M) (int, error) {
	ctx := context.Background()
	serverURL := os.Getenv("TEST_DATABASE_URL")
	if serverURL == "" {
		return 0, fmt.Errorf("set TEST_DATABASE_URL to a PostgreSQL server where the tests can create a database, see docs/testing.md")
	}
	admin, err := pgx.Connect(ctx, serverURL)
	if err != nil {
		return 0, err
	}
	defer func() { _ = admin.Close(ctx) }()
	name := "api_test_" + strings.ReplaceAll(uuid.NewString(), "-", "")
	if _, err := admin.Exec(ctx, "CREATE DATABASE "+name); err != nil {
		return 0, err
	}
	defer func() { _, _ = admin.Exec(ctx, "DROP DATABASE "+name+" WITH (FORCE)") }()

	config, err := pgxpool.ParseConfig(serverURL)
	if err != nil {
		return 0, err
	}
	config.ConnConfig.Database = name
	if pool, err = pgxpool.NewWithConfig(ctx, config); err != nil {
		return 0, err
	}
	defer pool.Close()
	if err := database.Migrate(ctx, pool); err != nil {
		return 0, err
	}

	document, err := openapi3.NewLoader().LoadFromFile("../../contract/openapi.yaml")
	if err != nil {
		return 0, err
	}
	if err := document.Validate(ctx); err != nil {
		return 0, err
	}
	if contract, err = gorillamux.NewRouter(document); err != nil {
		return 0, err
	}

	if signingKey, err = ecdsa.GenerateKey(elliptic.P256(), rand.Reader); err != nil {
		return 0, err
	}
	identityProvider := httptest.NewServer(http.HandlerFunc(publicKeys))
	defer identityProvider.Close()
	api, err := startAPI(identityProvider.URL, logs)
	if err != nil {
		return 0, err
	}
	defer api.Close()
	address = api.URL
	return m.Run(), nil
}

func startAPI(keysURL string, logs io.Writer) (*httptest.Server, error) {
	handler, err := httpapi.NewHandler(
		changespostgres.UnitOfWork{Database: pool}, changespostgres.Reader{Database: pool},
		httpapi.Identity{Issuer: issuer, KeysURL: keysURL},
		slog.New(slog.NewJSONHandler(logs, nil)),
	)
	if err != nil {
		return nil, err
	}
	return httptest.NewServer(handler), nil
}

func publicKeys(response http.ResponseWriter, _ *http.Request) {
	key := jose.JSONWebKey{Key: signingKey.Public(), KeyID: "test", Algorithm: "ES256"}
	_ = json.NewEncoder(response).Encode(jose.JSONWebKeySet{Keys: []jose.JSONWebKey{key}})
}

type lockedBuffer struct {
	mutex  sync.Mutex
	buffer bytes.Buffer
}

func (locked *lockedBuffer) Write(line []byte) (int, error) {
	locked.mutex.Lock()
	defer locked.mutex.Unlock()
	return locked.buffer.Write(line)
}

func (locked *lockedBuffer) String() string {
	locked.mutex.Lock()
	defer locked.mutex.Unlock()
	return locked.buffer.String()
}

// home is a new home with two people, each with a phone.
type home struct {
	id     string
	marina phone
	caio   phone
}

func newHome(t *testing.T) home {
	t.Helper()
	ctx, id, marina, caio := context.Background(), newID(), newID(), newID()
	for _, statement := range []struct {
		sql       string
		arguments []any
	}{
		{"INSERT INTO home (id) VALUES ($1)", []any{id}},
		{"INSERT INTO person (id, name) VALUES ($1, 'Marina'), ($2, 'Caio')", []any{marina, caio}},
		{"INSERT INTO member (person_id, home_id) VALUES ($1, $3), ($2, $3)", []any{marina, caio, id}},
	} {
		if _, err := pool.Exec(ctx, statement.sql, statement.arguments...); err != nil {
			t.Fatal(err)
		}
	}
	t.Cleanup(func() {
		for _, text := range []string{"Marina", "Caio", "fern", "Fern"} {
			if strings.Contains(logs.String(), text) {
				t.Errorf("a log has text that a person typed: %q", text)
			}
		}
	})
	newPhone := func(person string) phone {
		return phone{t, address, id, person, login(person, time.Now().Add(time.Hour))}
	}
	return home{id, newPhone(marina), newPhone(caio)}
}

func newID() string { return uuid.Must(uuid.NewV7()).String() }

func login(person string, expires time.Time) string {
	return signed(map[string]any{"iss": issuer, "aud": "authenticated", "sub": person, "exp": expires.Unix()})
}

func signed(claims map[string]any) string {
	key := jose.SigningKey{Algorithm: jose.ES256, Key: jose.JSONWebKey{Key: signingKey, KeyID: "test"}}
	signer, err := jose.NewSigner(key, nil)
	if err != nil {
		panic(err)
	}
	payload, err := json.Marshal(claims)
	if err != nil {
		panic(err)
	}
	signature, err := signer.Sign(payload)
	if err != nil {
		panic(err)
	}
	token, err := signature.CompactSerialize()
	if err != nil {
		panic(err)
	}
	return token
}

type phone struct {
	t       *testing.T
	address string
	home    string
	person  string
	login   string
}

type fields = map[string]any

type answer struct {
	status int
	body   string
}

// reason is empty when the answer does not give one.
func (answer answer) reason() string {
	var rejection struct{ Reason string }
	_ = json.Unmarshal([]byte(answer.body), &rejection)
	return rejection.Reason
}

// request is what the phone sends. The key is left out when it is empty.
type request struct {
	method, path, key string
	body              any
}

func (phone phone) send(request request) answer {
	phone.t.Helper()
	content, isRaw := request.body.(string)
	if !isRaw && request.body != nil {
		encoded, err := json.Marshal(request.body)
		if err != nil {
			phone.t.Fatal(err)
		}
		content = string(encoded)
	}
	sent, err := http.NewRequestWithContext(phone.t.Context(), request.method, phone.address+"/v1/homes/"+phone.home+request.path, strings.NewReader(content))
	if err != nil {
		phone.t.Fatal(err)
	}
	if request.body != nil {
		sent.Header.Set("Content-Type", "application/json")
	}
	if request.key != "" {
		sent.Header.Set("Idempotency-Key", request.key)
	}
	if phone.login != "" {
		sent.Header.Set("Authorization", "Bearer "+phone.login)
	}
	response, err := http.DefaultClient.Do(sent)
	if err != nil {
		phone.t.Fatal(err)
	}
	defer func() { _ = response.Body.Close() }()
	body, err := io.ReadAll(response.Body)
	if err != nil {
		phone.t.Fatal(err)
	}
	if response.StatusCode != http.StatusInternalServerError {
		followsContract(phone.t, sent, response, body)
	}
	return answer{response.StatusCode, string(body)}
}

func followsContract(t *testing.T, sent *http.Request, response *http.Response, body []byte) {
	t.Helper()
	inContract := sent.Clone(context.Background())
	inContract.URL.Scheme, inContract.URL.Host, inContract.Host = "", "", ""
	route, parameters, err := contract.FindRoute(inContract)
	if err != nil {
		t.Fatal(err)
	}
	input := &openapi3filter.ResponseValidationInput{
		RequestValidationInput: &openapi3filter.RequestValidationInput{Request: inContract, PathParams: parameters, Route: route},
		Status:                 response.StatusCode,
		Header:                 response.Header,
		Options:                &openapi3filter.Options{IncludeResponseStatus: true},
	}
	if err := openapi3filter.ValidateResponse(context.Background(), input.SetBodyBytes(body)); err != nil {
		t.Errorf("%s %s does not follow the contract: %v", sent.Method, sent.URL.Path, err)
	}
}

// change sends a change that must be accepted, with a new key.
func (phone phone) change(path string, body fields) {
	phone.t.Helper()
	wantStatus(phone.t, phone.send(request{"POST", path, newID(), body}), http.StatusNoContent)
}

func (phone phone) addRoutine(name string) string {
	phone.t.Helper()
	id := newID()
	phone.change("/routines", routine(id, name))
	return id
}

func (phone phone) complete(routine, completedAt string) string {
	phone.t.Helper()
	id := newID()
	phone.change("/completions", completion(id, routine, completedAt))
	return id
}

func routine(id, name string) fields {
	return fields{"id": id, "name": name, "category": "plants", "date": "2026-12-26", "createdAt": "2026-12-26T11:00:00Z"}
}

func completion(id, routine, completedAt string) fields {
	return fields{"id": id, "routineId": routine, "taskDate": "2026-12-26", "completedAt": completedAt}
}

type changes struct {
	People      []fields
	Routines    []fields
	Completions []fields
	Cursor      int64
	More        bool
}

func (phone phone) changesAfter(cursor int64) changes {
	phone.t.Helper()
	answer := phone.send(request{method: "GET", path: fmt.Sprintf("/changes?after=%d", cursor)})
	wantStatus(phone.t, answer, http.StatusOK)
	var received changes
	if err := json.Unmarshal([]byte(answer.body), &received); err != nil {
		phone.t.Fatal(err)
	}
	return received
}

func (phone phone) everything() changes {
	phone.t.Helper()
	return phone.changesAfter(0)
}

func wantStatus(t *testing.T, got answer, want int) {
	t.Helper()
	if got.status != want {
		t.Fatalf("got status %d, want %d", got.status, want)
	}
}

func wantEqual(t *testing.T, got, want any) {
	t.Helper()
	gotText, _ := json.Marshal(got)
	wantText, _ := json.Marshal(want)
	if !bytes.Equal(gotText, wantText) {
		t.Errorf("got  %s\nwant %s", gotText, wantText)
	}
}
