// Package postgres opens the transactions that every subject works in,
// and keeps in PostgreSQL the version of each home and the changes it already applied.
package postgres

import (
	"context"
	"errors"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/adapters/database"
	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/changes/postgres/queries"
	"ourhome.app/api/internal/homes"
	homespostgres "ourhome.app/api/internal/homes/postgres"
	"ourhome.app/api/internal/tasks"
	taskspostgres "ourhome.app/api/internal/tasks/postgres"
)

// UnitOfWork implements changes.UnitOfWork with a transaction.
type UnitOfWork struct {
	Database *pgxpool.Pool
}

var _ changes.UnitOfWork = UnitOfWork{}

// Run updates the home's row first, which makes other changes to the same home wait for this one.
func (unitOfWork UnitOfWork) Run(ctx context.Context, homeID uuid.UUID, work func(changes.Repositories) error) error {
	return database.WithoutContent(pgx.BeginFunc(ctx, unitOfWork.Database, func(transaction pgx.Tx) error {
		statements := queries.New(transaction)
		version, err := statements.NextVersion(ctx, homeID)
		if errors.Is(err, pgx.ErrNoRows) {
			return homes.ErrNoSuchHome
		}
		if err != nil {
			return err
		}
		return work(repositories{
			homes:   homespostgres.NewRepository(transaction, homeID),
			changes: repository{statements, homeID},
			tasks:   taskspostgres.NewRepository(transaction, homeID, version),
		})
	}))
}

// repositories all work in the same transaction. A new subject adds its own here.
type repositories struct {
	homes   homespostgres.Repository
	changes repository
	tasks   taskspostgres.Repository
}

func (repositories repositories) Homes() homes.Repository     { return repositories.homes }
func (repositories repositories) Changes() changes.Repository { return repositories.changes }
func (repositories repositories) Tasks() tasks.Repository     { return repositories.tasks }
