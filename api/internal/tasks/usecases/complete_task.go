package usecases

import (
	"context"

	"ourhome.app/api/internal/tasks"
)

// CompleteTask keeps every completion, even when both people completed the same task. The phones decide which one counts.
// It changes nothing when the completion exists, so an undone one stays undone.
func CompleteTask(ctx context.Context, repository tasks.Repository, completion tasks.Completion) error {
	existing, err := repository.Completion(ctx, completion.ID)
	if err != nil || existing != nil {
		return err
	}
	routine, err := repository.Routine(ctx, completion.RoutineID)
	if err != nil {
		return err
	}
	if routine == nil {
		return tasks.RoutineNotFound
	}
	return repository.SaveCompletion(ctx, completion)
}
