// Package homes decides who may see and change a home, makes each change count once, and tells what changed.
package homes

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/tasks"
)

// Homes keeps everything that belongs to the homes.
type Homes interface {
	IsMember(ctx context.Context, personID, homeID uuid.UUID) (bool, error)
	// Change gives one home to work. Changes to a home happen one at a time,
	// and everything work did is kept only if it returns no error.
	Change(ctx context.Context, homeID uuid.UUID, work func(Home) error) error
	// ChangedAfter has everything that changed after the cursor, and a cursor that skips nothing.
	ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (Changed, error)
}

// Home is one home while it is being changed.
type Home interface {
	tasks.Repository
	WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error)
	SaveChange(ctx context.Context, change Change) error
}
