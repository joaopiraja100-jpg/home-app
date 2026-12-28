// Package postgres keeps in PostgreSQL who belongs to each home, its version and the changes it already applied.
// It opens the transaction that each subject works in.
package postgres

import (
	"context"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/adapters/database"
	"ourhome.app/api/internal/homes"
	"ourhome.app/api/internal/homes/postgres/queries"
	taskspostgres "ourhome.app/api/internal/tasks/postgres"
)

// Homes implements homes.Homes.
type Homes struct {
	Database *pgxpool.Pool
}

var _ homes.Homes = Homes{}

// home is one home inside a transaction. A new subject adds its repository here.
type home struct {
	taskspostgres.Repository
	queries *queries.Queries
	id      uuid.UUID
}

// IsMember says whether the person belongs to the home.
func (all Homes) IsMember(ctx context.Context, personID, homeID uuid.UUID) (bool, error) {
	member, err := queries.New(all.Database).IsMember(ctx, queries.IsMemberParams{PersonID: personID, HomeID: homeID})
	return member, database.WithoutContent(err)
}

// Change updates the home's row first, which makes other changes to the same home wait for this one.
func (all Homes) Change(ctx context.Context, homeID uuid.UUID, work func(homes.Home) error) error {
	return database.WithoutContent(pgx.BeginFunc(ctx, all.Database, func(transaction pgx.Tx) error {
		statements := queries.New(transaction)
		version, err := statements.NextVersion(ctx, homeID)
		if err != nil {
			return err
		}
		return work(home{taskspostgres.NewRepository(transaction, homeID, version), statements, homeID})
	}))
}

// ChangedAfter reads everything from one snapshot, so that the cursor matches the rows.
func (all Homes) ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (homes.Changed, error) {
	var changed homes.Changed
	snapshot := pgx.TxOptions{IsoLevel: pgx.RepeatableRead, AccessMode: pgx.ReadOnly}
	err := pgx.BeginTxFunc(ctx, all.Database, snapshot, func(transaction pgx.Tx) error {
		statements := queries.New(transaction)
		var err error
		if changed.Cursor, err = statements.CurrentVersion(ctx, homeID); err != nil {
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

func (home home) WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error) {
	return home.queries.WasApplied(ctx, queries.WasAppliedParams{HomeID: home.id, ID: changeID})
}

func (home home) SaveChange(ctx context.Context, change homes.Change) error {
	return home.queries.SaveChange(ctx, queries.SaveChangeParams{HomeID: home.id, ID: change.ID, PersonID: change.PersonID})
}
