package changes

import (
	"github.com/google/uuid"

	"ourhome.app/api/internal/homes"
	"ourhome.app/api/internal/tasks"
)

// Change is something a person did on a phone. Its ID was created there, together with the change.
type Change struct {
	ID       uuid.UUID
	HomeID   uuid.UUID
	PersonID uuid.UUID
}

// HomeChanges is what changed in a home, for a phone to catch up.
type HomeChanges struct {
	Cursor      int64
	People      []homes.Person
	Routines    []tasks.Routine
	Completions []tasks.Completion
}
