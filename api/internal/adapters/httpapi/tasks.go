package httpapi

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/adapters/httpapi/contract"
	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/tasks"
	"ourhome.app/api/internal/tasks/usecases"
)

func (server server) apply(ctx context.Context, homeID, key uuid.UUID, work func(changes.Home) error) error {
	change := changes.Change{ID: key, HomeID: homeID, PersonID: personOf(ctx)}
	applied, err := changes.Apply(ctx, server.homes, change, work)
	if err != nil {
		return err
	}
	entryOf(ctx).outcome = "repeated"
	if applied {
		entryOf(ctx).outcome = "applied"
	}
	return nil
}

func (server server) AddRoutine(
	ctx context.Context, request contract.AddRoutineRequestObject,
) (contract.AddRoutineResponseObject, error) {
	routine := tasks.Routine{
		ID:        request.Body.ID,
		Name:      request.Body.Name,
		Category:  string(request.Body.Category),
		Date:      request.Body.Date.Time,
		CreatedAt: request.Body.CreatedAt,
	}
	err := server.apply(ctx, request.HomeID, request.Params.IdempotencyKey, func(home changes.Home) error {
		return usecases.AddRoutine(ctx, home, routine)
	})
	return contract.AddRoutine204Response{}, err
}

func (server server) CompleteTask(
	ctx context.Context, request contract.CompleteTaskRequestObject,
) (contract.CompleteTaskResponseObject, error) {
	completion := tasks.Completion{
		ID:          request.Body.ID,
		RoutineID:   request.Body.RoutineID,
		TaskDate:    request.Body.TaskDate.Time,
		CompletedAt: request.Body.CompletedAt,
		CompletedBy: personOf(ctx),
	}
	err := server.apply(ctx, request.HomeID, request.Params.IdempotencyKey, func(home changes.Home) error {
		return usecases.CompleteTask(ctx, home, completion)
	})
	return contract.CompleteTask204Response{}, err
}

func (server server) UndoCompletion(
	ctx context.Context, request contract.UndoCompletionRequestObject,
) (contract.UndoCompletionResponseObject, error) {
	err := server.apply(ctx, request.HomeID, request.Params.IdempotencyKey, func(home changes.Home) error {
		return usecases.UndoCompletion(ctx, home, request.CompletionID, request.Body.UndoneAt)
	})
	return contract.UndoCompletion204Response{}, err
}
