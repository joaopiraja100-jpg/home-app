// Package postgres has what every subject shares in PostgreSQL: the tables and how errors reach the logs.
// Each subject has a folder of its own, with its SQL. Nothing outside this folder knows SQL.
package postgres

//go:generate go run github.com/sqlc-dev/sqlc/cmd/sqlc@v1.32.0 generate

import (
	"context"
	"embed"
	"io/fs"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/jackc/pgx/v5/stdlib"
	"github.com/pressly/goose/v3"
)

//go:embed migrations
var migrations embed.FS

// Migrate brings the tables to the version this code expects.
func Migrate(ctx context.Context, database *pgxpool.Pool) error {
	files, err := fs.Sub(migrations, "migrations")
	if err != nil {
		return err
	}
	provider, err := goose.NewProvider(goose.DialectPostgres, stdlib.OpenDBFromPool(database), files)
	if err != nil {
		return err
	}
	_, err = provider.Up(ctx)
	return err
}
