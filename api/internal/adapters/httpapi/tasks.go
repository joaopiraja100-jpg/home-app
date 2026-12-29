package httpapi

import (
	"context"

	"github.com/google/uuid"

	"ourhome.app/api/internal/adapters/httpapi/contract"
	"ourhome.app/api/internal/changes"
	changesusecases "ourhome.app/api/internal/changes/usecases"
	"ourhome.app/api/internal/tasks"
	tasksusecases "ourhome.app/api/internal/tasks/usecases"
	"ourhome.app/api/internal/unitofwork"
)

// A category that exists on only one side fails the linter.
var (
	categoriesFromContract = map[contract.Category]tasks.Category{
		contract.Home:     tasks.CategoryHome,
		contract.Plants:   tasks.CategoryPlants,
		contract.Pets:     tasks.CategoryPets,
		contract.Personal: tasks.CategoryPersonal,
	}
	categoriesToContract = map[tasks.Category]contract.Category{
		tasks.CategoryHome:     contract.Home,
		tasks.CategoryPlants:   contract.Plants,
		tasks.CategoryPets:     contract.Pets,
		tasks.CategoryPersonal: contract.Personal,
	}
)

func (server server) apply(ctx context.Context, homeID, key uuid.UUID, work func(unitofwork.Repositories) error) error {
	change := changes.Change{ID: key, HomeID: homeID, PersonID: personOf(ctx)}
	applied, err := changesusecases.ApplyChange(ctx, server.unitOfWork, change, work)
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
		Category:  categoriesFromContract[request.Body.Category],
		Date:      request.Body.Date.Time,
		CreatedAt: request.Body.CreatedAt,
	}
	err := server.apply(ctx, request.HomeID, request.Params.IdempotencyKey, func(repositories unitofwork.Repositories) error {
		return tasksusecases.AddRoutine(ctx, repositories.Tasks(), routine)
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
	err := server.apply(ctx, request.HomeID, request.Params.IdempotencyKey, func(repositories unitofwork.Repositories) error {
		return tasksusecases.CompleteTask(ctx, repositories.Tasks(), completion)
	})
	return contract.CompleteTask204Response{}, err
}

func (server server) UndoCompletion(
	ctx context.Context, request contract.UndoCompletionRequestObject,
) (contract.UndoCompletionResponseObject, error) {
	err := server.apply(ctx, request.HomeID, request.Params.IdempotencyKey, func(repositories unitofwork.Repositories) error {
		return tasksusecases.UndoCompletion(ctx, repositories.Tasks(), request.CompletionID, request.Body.UndoneAt)
	})
	return contract.UndoCompletion204Response{}, err
}
