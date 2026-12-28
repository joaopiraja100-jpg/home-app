package tasks

import (
	"context"

	"github.com/google/uuid"
)

// Repository keeps the routines and completions of one home.
type Repository interface {
	// Routine is nil when the home has no such routine.
	Routine(ctx context.Context, id uuid.UUID) (*Routine, error)
	// SaveRoutine adds a routine. It fails if the home has it, because nothing changes a routine yet.
	SaveRoutine(ctx context.Context, routine Routine) error
	// Completion is nil when the home has no such completion.
	Completion(ctx context.Context, id uuid.UUID) (*Completion, error)
	// SaveCompletion adds a completion, or replaces all of it if the home has it.
	SaveCompletion(ctx context.Context, completion Completion) error
}
