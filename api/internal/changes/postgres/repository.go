// Package postgres keeps in PostgreSQL who belongs to each home, its version and the changes it already applied.
// It opens the transaction that each subject works in.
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
	"ourhome.app/api/internal/tasks"
	taskspostgres "ourhome.app/api/internal/tasks/postgres"
)

// Repository implements changes.Repository.
type Repository struct {
	Database *pgxpool.Pool
}

var _ changes.Repository = Repository{}

// unitOfWork is a transaction that holds one home. A new subject adds its repository here.
type unitOfWork struct {
	queries *queries.Queries
	homeID  uuid.UUID
	tasks   taskspostgres.Repository
}

// Change updates the home's row first, which makes other changes to the same home wait for this one.
func (repository Repository) Change(ctx context.Context, homeID uuid.UUID, work func(changes.UnitOfWork) error) error {
	return database.WithoutContent(pgx.BeginFunc(ctx, repository.Database, func(transaction pgx.Tx) error {
		statements := queries.New(transaction)
		version, err := statements.NextVersion(ctx, homeID)
		if errors.Is(err, pgx.ErrNoRows) {
			return homes.ErrNoSuchHome
		}
		if err != nil {
			return err
		}
		return work(unitOfWork{statements, homeID, taskspostgres.NewRepository(transaction, homeID, version)})
	}))
}

// ChangedAfter reads everything from one snapshot, so that the cursor matches the rows.
func (repository Repository) ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (changes.HomeChanges, error) {
	var changed changes.HomeChanges
	snapshot := pgx.TxOptions{IsoLevel: pgx.RepeatableRead, AccessMode: pgx.ReadOnly}
	err := pgx.BeginTxFunc(ctx, repository.Database, snapshot, func(transaction pgx.Tx) error {
		statements := queries.New(transaction)
		var err error
		changed.Cursor, err = statements.CurrentVersion(ctx, homeID)
		if errors.Is(err, pgx.ErrNoRows) {
			return homes.ErrNoSuchHome
		}
		if err != nil {
			return err
		}
		people, err := statements.PeopleOf(ctx, homeID)
		if err != nil {
			return err
		}
		for _, row := range people {
			changed.People = append(changed.People, homes.Person{ID: row.ID, Name: row.Name})
		}
		if changed.Routines, err = taskspostgres.RoutinesAfter(ctx, transaction, homeID, cursor); err != nil {
			return err
		}
		changed.Completions, err = taskspostgres.CompletionsAfter(ctx, transaction, homeID, cursor)
		return err
	})
	return changed, database.WithoutContent(err)
}

func (unit unitOfWork) Tasks() tasks.Repository { return unit.tasks }

func (unit unitOfWork) HasMember(ctx context.Context, personID uuid.UUID) (bool, error) {
	return unit.queries.HasMember(ctx, queries.HasMemberParams{HomeID: unit.homeID, PersonID: personID})
}

func (unit unitOfWork) WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error) {
	return unit.queries.WasApplied(ctx, queries.WasAppliedParams{HomeID: unit.homeID, ID: changeID})
}

func (unit unitOfWork) SaveChange(ctx context.Context, change changes.Change) error {
	return unit.queries.SaveChange(ctx, queries.SaveChangeParams{HomeID: unit.homeID, ID: change.ID, PersonID: change.PersonID})
}
