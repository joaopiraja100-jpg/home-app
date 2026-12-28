// Package postgres keeps the homes in PostgreSQL. It is the only code that knows SQL.
package postgres

//go:generate go run github.com/sqlc-dev/sqlc/cmd/sqlc@v1.32.0 generate

import (
	"context"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/adapters/postgres/queries"
	"ourhome.app/api/internal/homes"
)

// Homes implements homes.Homes.
type Homes struct {
	Database *pgxpool.Pool
}

var _ homes.Homes = Homes{}

// home is one home inside a transaction. Its rows are saved with the version that this change gave the home.
type home struct {
	queries *queries.Queries
	id      uuid.UUID
	version int64
}

// IsMember says whether the person belongs to the home.
func (all Homes) IsMember(ctx context.Context, personID, homeID uuid.UUID) (bool, error) {
	member, err := queries.New(all.Database).IsMember(ctx, queries.IsMemberParams{PersonID: personID, HomeID: homeID})
	return member, withoutContent(err)
}

// Change updates the home's row first, which makes other changes to the same home wait for this one.
func (all Homes) Change(ctx context.Context, homeID uuid.UUID, work func(homes.Home) error) error {
	return withoutContent(pgx.BeginFunc(ctx, all.Database, func(transaction pgx.Tx) error {
		statements := queries.New(transaction)
		version, err := statements.NextVersion(ctx, homeID)
		if err != nil {
			return err
		}
		return work(home{statements, homeID, version})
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
		routines, err := statements.RoutinesAfter(ctx, queries.RoutinesAfterParams{HomeID: homeID, Cursor: cursor})
		if err != nil {
			return err
		}
		for _, row := range routines {
			changed.Routines = append(changed.Routines, toRoutine(row))
		}
		completions, err := statements.CompletionsAfter(ctx, queries.CompletionsAfterParams{HomeID: homeID, Cursor: cursor})
		if err != nil {
			return err
		}
		for _, row := range completions {
			changed.Completions = append(changed.Completions, toCompletion(row))
		}
		return nil
	})
	return changed, withoutContent(err)
}

func (home home) WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error) {
	return home.queries.WasApplied(ctx, queries.WasAppliedParams{HomeID: home.id, ID: changeID})
}

func (home home) SaveChange(ctx context.Context, change homes.Change) error {
	return home.queries.SaveChange(ctx, queries.SaveChangeParams{HomeID: home.id, ID: change.ID, PersonID: change.PersonID})
}
