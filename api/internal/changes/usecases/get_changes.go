package usecases

import (
	"context"
	"slices"

	"github.com/google/uuid"

	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/homes"
)

// GetChanges tells a person what changed in the home after the cursor. Zero is everything.
func GetChanges(
	ctx context.Context, repository changes.Repository, personID, homeID uuid.UUID, cursor int64,
) (changes.HomeChanges, error) {
	changed, err := repository.ChangedAfter(ctx, homeID, cursor)
	if err != nil {
		return changes.HomeChanges{}, err
	}
	if !slices.ContainsFunc(changed.People, func(person homes.Person) bool { return person.ID == personID }) {
		return changes.HomeChanges{}, homes.ErrNoSuchHome
	}
	return changed, nil
}
