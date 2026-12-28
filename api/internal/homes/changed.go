package homes

import (
	"context"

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

// ChangedAfter tells a person what changed in the home after the cursor. Zero is everything.
func ChangedAfter(ctx context.Context, homes Homes, personID, homeID uuid.UUID, cursor int64) (Changed, error) {
	if err := allow(ctx, homes, personID, homeID); err != nil {
		return Changed{}, err
	}
	return homes.ChangedAfter(ctx, homeID, cursor)
}
