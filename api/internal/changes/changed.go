package changes

import (
	"context"
	"slices"

	"github.com/google/uuid"

	"ourhome.app/api/internal/tasks"
)

// Person is someone who belongs to a home.
type Person struct {
	ID   uuid.UUID
	Name string
}

// Changed is what a phone needs to catch up.
type Changed struct {
	Cursor      int64
	People      []Person
	Routines    []tasks.Routine
	Completions []tasks.Completion
}

// After tells a person what changed in the home after the cursor. Zero is everything.
func After(ctx context.Context, homes Homes, personID, homeID uuid.UUID, cursor int64) (Changed, error) {
	changed, err := homes.ChangedAfter(ctx, homeID, cursor)
	if err != nil {
		return Changed{}, err
	}
	if !slices.ContainsFunc(changed.People, func(person Person) bool { return person.ID == personID }) {
		return Changed{}, ErrNoSuchHome
	}
	return changed, nil
}
