package database

import (
	"context"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/changes"
	changespostgres "ourhome.app/api/internal/changes/postgres"
	"ourhome.app/api/internal/homes"
	homespostgres "ourhome.app/api/internal/homes/postgres"
	"ourhome.app/api/internal/tasks"
	taskspostgres "ourhome.app/api/internal/tasks/postgres"
	"ourhome.app/api/internal/unitofwork"
)

// UnitOfWork implements unitofwork.UnitOfWork with a transaction.
type UnitOfWork struct {
	Pool *pgxpool.Pool
}

var _ unitofwork.UnitOfWork = UnitOfWork{}

// Run takes the next version of the home first, which makes other changes to the same home wait for this one.
func (unitOfWork UnitOfWork) Run(ctx context.Context, homeID uuid.UUID, work func(unitofwork.Repositories) error) error {
	return withoutContent(pgx.BeginFunc(ctx, unitOfWork.Pool, func(transaction pgx.Tx) error {
		version, err := changespostgres.NextVersion(ctx, transaction, homeID)
		if err != nil {
			return err
		}
		return work(repositories{
			homes:   homespostgres.NewRepository(transaction, homeID),
			changes: changespostgres.NewRepository(transaction, homeID),
			tasks:   taskspostgres.NewRepository(transaction, homeID, version),
		})
	}))
}

// repositories all work in the same transaction. A new subject adds its own here.
type repositories struct {
	homes   homespostgres.Repository
	changes changespostgres.Repository
	tasks   taskspostgres.Repository
}

func (repositories repositories) Homes() homes.Repository     { return repositories.homes }
func (repositories repositories) Changes() changes.Repository { return repositories.changes }
func (repositories repositories) Tasks() tasks.Repository     { return repositories.tasks }
