package postgres

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/changes/postgres/queries"
)

// repository implements changes.Repository for one home, inside the transaction of one change.
type repository struct {
	queries *queries.Queries
	homeID  uuid.UUID
}

func (repository repository) WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error) {
	return repository.queries.WasApplied(ctx, queries.WasAppliedParams{HomeID: repository.homeID, ID: changeID})
}

func (repository repository) Save(ctx context.Context, change changes.Change) error {
	return repository.queries.SaveChange(ctx, queries.SaveChangeParams{
		HomeID: repository.homeID, ID: change.ID, PersonID: change.PersonID,
	})
}
