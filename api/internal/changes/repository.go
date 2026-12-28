// Package changes makes each change count once and tells what changed. Every subject goes through it.
package changes

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/tasks"
)

// Repository keeps every home and what is in it. Both functions return homes.ErrNoSuchHome when there is no such home.
type Repository interface {
	// Change gives one home to work. Changes to a home happen one at a time,
	// and everything work did is kept only if it returns no error.
	Change(ctx context.Context, homeID uuid.UUID, work func(UnitOfWork) error) error
	// ChangedAfter has everyone in the home, everything that changed after the cursor, and a cursor that skips nothing.
	ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (HomeChanges, error)
}

// UnitOfWork is one home while a change is made to it: all that is done through it is kept, or none of it.
// A new subject adds its repository here.
type UnitOfWork interface {
	Tasks() tasks.Repository
	HasMember(ctx context.Context, personID uuid.UUID) (bool, error)
	WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error)
	SaveChange(ctx context.Context, change Change) error
}
