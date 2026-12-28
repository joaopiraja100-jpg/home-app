package tasks

import (
	"context"

	"github.com/google/uuid"
)

// Repository keeps the routines and completions of one home.
type Repository interface {
	// Routine is nil when the home has no such routine.
	Routine(ctx context.Context, id uuid.UUID) (*Routine, error)
	SaveRoutine(ctx context.Context, routine Routine) error
	// Completion is nil when the home has no such completion.
	Completion(ctx context.Context, id uuid.UUID) (*Completion, error)
	SaveCompletion(ctx context.Context, completion Completion) error
}
