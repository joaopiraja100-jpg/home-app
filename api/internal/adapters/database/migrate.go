// Package database has what every subject shares in PostgreSQL: the tables, the transactions and how errors reach the logs.
// The SQL of each subject is in its own postgres folder.
package database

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
func Migrate(ctx context.Context, pool *pgxpool.Pool) error {
	files, err := fs.Sub(migrations, "migrations")
	if err != nil {
		return err
	}
	provider, err := goose.NewProvider(goose.DialectPostgres, stdlib.OpenDBFromPool(pool), files)
	if err != nil {
		return err
	}
	_, err = provider.Up(ctx)
	return err
}
