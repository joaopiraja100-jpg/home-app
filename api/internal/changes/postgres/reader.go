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
	taskspostgres "ourhome.app/api/internal/tasks/postgres"
)

// Reader implements changes.Reader.
type Reader struct {
	Database *pgxpool.Pool
}

var _ changes.Reader = Reader{}

// ChangedAfter reads everything from one snapshot, so that the cursor matches the rows.
func (reader Reader) ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (changes.HomeChanges, error) {
	var changed changes.HomeChanges
	snapshot := pgx.TxOptions{IsoLevel: pgx.RepeatableRead, AccessMode: pgx.ReadOnly}
	err := pgx.BeginTxFunc(ctx, reader.Database, snapshot, func(transaction pgx.Tx) error {
		var err error
		changed.Cursor, err = queries.New(transaction).CurrentVersion(ctx, homeID)
		if errors.Is(err, pgx.ErrNoRows) {
			return homes.ErrNoSuchHome
		}
		if err != nil {
			return err
		}
		if changed.People, err = homespostgres.PeopleOf(ctx, transaction, homeID); err != nil {
			return err
		}
		if changed.Routines, err = taskspostgres.RoutinesAfter(ctx, transaction, homeID, cursor); err != nil {
			return err
		}
		changed.Completions, err = taskspostgres.CompletionsAfter(ctx, transaction, homeID, cursor)
		return err
	})
	return changed, database.WithoutContent(err)
}
