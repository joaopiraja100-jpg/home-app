// Package changes makes each change count once and tells what changed. Every subject goes through it.
package changes

import (
	"context"

	"github.com/google/uuid"
)

// Repository keeps which changes one home already applied.
type Repository interface {
	WasApplied(ctx context.Context, changeID uuid.UUID) (bool, error)
	Save(ctx context.Context, change Change) error
}

// Reader tells what changed in a home, in every subject at once.
type Reader interface {
	// ChangedAfter has everyone in the home, everything that changed after the cursor, and a cursor that skips nothing.
	// It returns homes.ErrNoSuchHome when there is no such home.
	ChangedAfter(ctx context.Context, homeID uuid.UUID, cursor int64) (HomeChanges, error)
}
