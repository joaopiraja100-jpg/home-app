package database

import (
	"context"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"ourhome.app/api/internal/changes"
	changespostgres "ourhome.app/api/internal/changes/postgres"
	homespostgres "ourhome.app/api/internal/homes/postgres"
	taskspostgres "ourhome.app/api/internal/tasks/postgres"
)

// Reader implements changes.Reader.
type Reader struct {
	Pool *pgxpool.Pool
}

var _ changes.Reader = Reader{}

// ChangedAfter reads everything from one snapshot, so that the cursor matches the rows. A new subject adds its rows here.
func (reader Reader) ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (changes.HomeChanges, error) {
	var changed changes.HomeChanges
	snapshot := pgx.TxOptions{IsoLevel: pgx.RepeatableRead, AccessMode: pgx.ReadOnly}
	err := pgx.BeginTxFunc(ctx, reader.Pool, snapshot, func(transaction pgx.Tx) error {
		var err error
		if changed.Cursor, err = changespostgres.CurrentVersion(ctx, transaction, homeID); err != nil {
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
	return changed, withoutContent(err)
}
