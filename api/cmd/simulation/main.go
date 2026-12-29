// The API as the simulation runs it: the same one that serves the phones, with a new database, a home with
// two people made up for it, and a local stand-in for the login provider. It has no way around the login.
//
// TEST_DATABASE_URL is a PostgreSQL server where it can create a database, which it removes at the end.
// It writes one line to the standard output when it is ready, the logs of the API to the standard error,
// and stops when the standard input closes, so that it never outlives the simulation.
package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"log/slog"
	"net/http/httptest"
	"os"
	"strings"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/adapters/database"
	"ourhome.app/api/internal/adapters/httpapi"
	changespostgres "ourhome.app/api/internal/changes/postgres"
)

func main() {
	if err := run(context.Background()); err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(1)
	}
}

// ready is what the simulation needs to know to use the API.
type ready struct {
	Address string   `json:"address"`
	Home    string   `json:"home"`
	People  []person `json:"people"`
}

type person struct {
	ID    string `json:"id"`
	Name  string `json:"name"`
	Login string `json:"login"`
}

func run(ctx context.Context) error {
	pool, remove, err := newDatabase(ctx)
	if err != nil {
		return err
	}
	defer remove()

	logins, err := newLoginProvider()
	if err != nil {
		return err
	}
	defer logins.server.Close()

	handler, err := httpapi.NewHandler(
		changespostgres.UnitOfWork{Database: pool}, changespostgres.Reader{Database: pool},
		httpapi.Identity{Issuer: logins.server.URL, KeysURL: logins.server.URL},
		slog.New(slog.NewJSONHandler(os.Stderr, nil)),
	)
	if err != nil {
		return err
	}
	api := httptest.NewServer(handler)
	defer api.Close()

	home, people, err := newHome(ctx, pool, "Marina", "Caio")
	if err != nil {
		return err
	}
	for index := range people {
		if people[index].Login, err = logins.login(people[index].ID); err != nil {
			return err
		}
	}
	if err := json.NewEncoder(os.Stdout).Encode(ready{api.URL, home, people}); err != nil {
		return err
	}
	_, err = io.Copy(io.Discard, os.Stdin)
	return err
}

// newDatabase also returns what removes it.
func newDatabase(ctx context.Context) (*pgxpool.Pool, func(), error) {
	address := os.Getenv("TEST_DATABASE_URL")
	if address == "" {
		return nil, nil, errors.New("set TEST_DATABASE_URL to a PostgreSQL server where the simulation can create a database, see docs/testing.md")
	}
	config, err := pgxpool.ParseConfig(address)
	if err != nil {
		// The error repeats the address, which can have a password.
		return nil, nil, errors.New("TEST_DATABASE_URL is not a valid address")
	}
	admin, err := pgx.ConnectConfig(ctx, config.ConnConfig.Copy())
	if err != nil {
		return nil, nil, err
	}
	name := "simulation_" + strings.ReplaceAll(uuid.NewString(), "-", "")
	if _, err := admin.Exec(ctx, "CREATE DATABASE "+name); err != nil {
		return nil, nil, errors.Join(err, admin.Close(ctx))
	}
	remove := func() {
		if _, err := admin.Exec(ctx, "DROP DATABASE "+name+" WITH (FORCE)"); err != nil {
			fmt.Fprintln(os.Stderr, err)
		}
		_ = admin.Close(ctx)
	}
	config.ConnConfig.Database = name
	pool, err := pgxpool.NewWithConfig(ctx, config)
	if err != nil {
		remove()
		return nil, nil, err
	}
	if err := database.Migrate(ctx, pool); err != nil {
		pool.Close()
		remove()
		return nil, nil, err
	}
	return pool, func() { pool.Close(); remove() }, nil
}

func newHome(ctx context.Context, pool *pgxpool.Pool, names ...string) (string, []person, error) {
	home := uuid.NewString()
	if _, err := pool.Exec(ctx, "INSERT INTO home (id) VALUES ($1)", home); err != nil {
		return "", nil, err
	}
	people := make([]person, 0, len(names))
	for _, name := range names {
		member := person{ID: uuid.NewString(), Name: name}
		if _, err := pool.Exec(ctx, "INSERT INTO person (id, name) VALUES ($1, $2)", member.ID, member.Name); err != nil {
			return "", nil, err
		}
		if _, err := pool.Exec(ctx, "INSERT INTO member (person_id, home_id) VALUES ($1, $2)", member.ID, home); err != nil {
			return "", nil, err
		}
		people = append(people, member)
	}
	return home, people, nil
}
