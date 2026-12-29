package changes

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/homes"
	"ourhome.app/api/internal/tasks"
)

// UnitOfWork makes everything a change does count together.
type UnitOfWork interface {
	// Run keeps everything that work did, in any of the repositories, only if work returns no error.
	// Changes to a home happen one at a time. It returns homes.ErrNoSuchHome when there is no such home.
	Run(ctx context.Context, homeID uuid.UUID, work func(Repositories) error) error
}

// Repositories are the ones of a single home, and are good only until the work ends. A new subject adds its own here.
type Repositories interface {
	Homes() homes.Repository
	Changes() Repository
	Tasks() tasks.Repository
}
