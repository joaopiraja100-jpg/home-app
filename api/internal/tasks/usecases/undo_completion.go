package usecases

import (
	"context"
	"time"

	"github.com/google/uuid"

	"ourhome.app/api/internal/tasks"
)

// UndoCompletion keeps the first time it was undone.
func UndoCompletion(ctx context.Context, repository tasks.Repository, id uuid.UUID, undoneAt time.Time) error {
	completion, err := repository.Completion(ctx, id)
	if err != nil {
		return err
	}
	if completion == nil {
		return tasks.CompletionNotFound
	}
	if completion.UndoneAt != nil {
		return nil
	}
	completion.UndoneAt = &undoneAt
	return repository.SaveCompletion(ctx, *completion)
}
