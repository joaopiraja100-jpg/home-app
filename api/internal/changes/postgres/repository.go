// Package postgres keeps in PostgreSQL the version of each home and the changes it already applied.
package postgres

import (
	"context"
	"errors"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/changes/postgres/queries"
	"ourhome.app/api/internal/homes"
)

// Repository implements changes.Repository for one home, inside the transaction of one change.
type Repository struct {
	queries *queries.Queries
	homeID  uuid.UUID
}

var _ changes.Repository = Repository{}

// NewRepository works inside the transaction.
func NewRepository(transaction pgx.Tx, homeID uuid.UUID) Repository {
	return Repository{queries.New(transaction), homeID}
}

// WasApplied says whether the home has the change already.
func (repository Repository) WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error) {
	return repository.queries.WasApplied(ctx, queries.WasAppliedParams{HomeID: repository.homeID, ID: changeID})
}

// Save records that the change was applied.
func (repository Repository) Save(ctx context.Context, change changes.Change) error {
	return repository.queries.SaveChange(ctx, queries.SaveChangeParams{
		HomeID: repository.homeID, ID: change.ID, PersonID: change.PersonID,
	})
}

// NextVersion gives the home a new version. Until the transaction ends, other changes to the home wait for this one.
func NextVersion(ctx context.Context, transaction pgx.Tx, homeID uuid.UUID) (int64, error) {
	return versionOf(queries.New(transaction).NextVersion(ctx, homeID))
}

// CurrentVersion is the version of the last change in the home.
func CurrentVersion(ctx context.Context, transaction pgx.Tx, homeID uuid.UUID) (int64, error) {
	return versionOf(queries.New(transaction).CurrentVersion(ctx, homeID))
}

func versionOf(version int64, err error) (int64, error) {
	if errors.Is(err, pgx.ErrNoRows) {
		return 0, homes.ErrNoSuchHome
	}
	return version, err
}
