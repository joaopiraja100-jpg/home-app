package test

import (
	"context"
	"net/http"
	"net/http/httptest"
	"strings"
	"sync/atomic"
	"testing"
	"time"
)

func TestAnotherHomeAnswersLikeOneThatDoesNotExist(t *testing.T) {
	t.Parallel()
	home, other := newHome(t), newHome(t)
	fern := other.marina.addRoutine("Water the fern")
	completed := other.marina.complete(fern, "2026-12-26T11:12:00Z")
	before := other.marina.everything()

	intruder, lost := home.marina, home.marina
	intruder.home, lost.home = other.id, newID()
	for _, request := range []request{
		{method: "GET", path: "/changes"},
		{"POST", "/routines", newID(), routine(newID(), "Feed the fern")},
		{"POST", "/completions", newID(), completion(newID(), fern, "2026-12-26T11:12:00Z")},
		{"POST", "/completions/" + completed + "/undo", newID(), fields{"undoneAt": "2026-12-26T12:00:00Z"}},
	} {
		theirs, missing := intruder.send(request), lost.send(request)
		wantStatus(t, theirs, http.StatusNotFound)
		wantEqual(t, []any{theirs.status, theirs.body}, []any{missing.status, missing.body})
	}
	wantEqual(t, other.marina.everything(), before)
}

func TestOnlyAValidLoginIsAccepted(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	person, later := home.marina.person, time.Now().Add(time.Hour).Unix()
	for name, login := range map[string]string{
		"none":             "",
		"not a login":      "fern",
		"expired":          login(person, time.Now().Add(-time.Minute)),
		"another issuer":   signed(map[string]any{"iss": "https://other.test", "aud": "authenticated", "sub": person, "exp": later}),
		"another audience": signed(map[string]any{"iss": issuer, "aud": "anon", "sub": person, "exp": later}),
		"no person":        signed(map[string]any{"iss": issuer, "aud": "authenticated", "sub": "fern", "exp": later}),
		"changed":          home.marina.login[:len(home.marina.login)-6] + "AAAAAA",
	} {
		phone := home.marina
		phone.login = login
		if answer := phone.send(request{method: "GET", path: "/changes"}); answer.status != http.StatusUnauthorized {
			t.Errorf("%s: got status %d", name, answer.status)
		}
	}
}

// The provider of the keys is out for a while. The phone must keep its login and its queue.
func TestLoginThatCannotBeCheckedIsNotRefused(t *testing.T) {
	t.Parallel()
	for name, outage := range map[string]http.HandlerFunc{
		"no answer":    func(http.ResponseWriter, *http.Request) { panic(http.ErrAbortHandler) },
		"an error":     func(response http.ResponseWriter, _ *http.Request) { response.WriteHeader(http.StatusBadGateway) },
		"not the keys": func(response http.ResponseWriter, _ *http.Request) { _, _ = response.Write([]byte("Back soon")) },
	} {
		t.Run(name, func(t *testing.T) {
			t.Parallel()
			var restored atomic.Bool
			identityProvider := httptest.NewServer(http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
				if restored.Load() {
					publicKeys(response, request)
					return
				}
				outage(response, request)
			}))
			defer identityProvider.Close()
			lines := &lockedBuffer{}
			api, err := startAPI(identityProvider.URL, lines)
			if err != nil {
				t.Fatal(err)
			}
			defer api.Close()
			home := newHome(t)
			phone := home.marina
			phone.address = api.URL
			change := request{"POST", "/routines", newID(), routine(newID(), "Water the fern")}

			wantStatus(t, phone.send(change), http.StatusServiceUnavailable)
			if !strings.Contains(lines.String(), "fetching keys") {
				t.Errorf("the log does not say what failed: %s", lines.String())
			}
			wantEqual(t, len(home.caio.everything().Routines), 0)

			restored.Store(true)
			wantStatus(t, phone.send(change), http.StatusNoContent)
			phone.login = home.marina.login[:len(home.marina.login)-6] + "AAAAAA"
			wantStatus(t, phone.send(change), http.StatusUnauthorized)
		})
	}
}

// Marina's change arrives while she is leaving, and waits for that to finish.
func TestChangeOfSomeoneWhoJustLeftIsNotApplied(t *testing.T) {
	t.Parallel()
	home, ctx := newHome(t), context.Background()
	leaving, err := pool.Begin(ctx)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = leaving.Rollback(ctx) }()
	for _, statement := range []string{
		"UPDATE home SET version = version + 1 WHERE id = '" + home.id + "'",
		"DELETE FROM member WHERE person_id = '" + home.marina.person + "'",
	} {
		if _, err := leaving.Exec(ctx, statement); err != nil {
			t.Fatal(err)
		}
	}
	answered := make(chan answer, 1)
	go func() {
		answered <- home.marina.send(request{"POST", "/routines", newID(), routine(newID(), "Water the fern")})
	}()
	patience, cancel := context.WithTimeout(ctx, 10*time.Second)
	defer cancel()
	for waiting := false; !waiting; {
		query := "SELECT EXISTS (SELECT FROM pg_stat_activity WHERE $1 = ANY (pg_blocking_pids(pid)))"
		if err := pool.QueryRow(patience, query, leaving.Conn().PgConn().PID()).Scan(&waiting); err != nil {
			t.Fatal(err)
		}
	}
	if err := leaving.Commit(ctx); err != nil {
		t.Fatal(err)
	}

	wantStatus(t, <-answered, http.StatusNotFound)
	wantStatus(t, home.marina.send(request{method: "GET", path: "/changes"}), http.StatusNotFound)
	wantEqual(t, len(home.caio.everything().Routines), 0)
}
