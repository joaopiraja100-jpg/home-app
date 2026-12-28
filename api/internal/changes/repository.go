// Package changes decides who may see and change a home, makes each change count once, and tells what changed.
// It is the only package of rules that knows every subject.
package changes

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/tasks"
)

// Homes keeps every home and what is in it. Both functions return ErrNoSuchHome when there is no such home.
type Homes interface {
	// Change gives one home to work. Changes to a home happen one at a time,
	// and everything work did is kept only if it returns no error.
	Change(ctx context.Context, homeID uuid.UUID, work func(Home) error) error
	// ChangedAfter has everyone in the home, everything that changed after the cursor, and a cursor that skips nothing.
	ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (Changed, error)
}

// Home is one home while it is being changed.
type Home interface {
	tasks.Repository
	HasMember(ctx context.Context, personID uuid.UUID) (bool, error)
	WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error)
	SaveChange(ctx context.Context, change Change) error
}
