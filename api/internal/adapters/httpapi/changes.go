package httpapi

import (
	"context"

	"github.com/oapi-codegen/runtime/types"

	"ourhome.app/api/internal/adapters/httpapi/contract"
	"ourhome.app/api/internal/homes"
)

func (server server) GetChanges(
	ctx context.Context, request contract.GetChangesRequestObject,
) (contract.GetChangesResponseObject, error) {
	var cursor int64
	if request.Params.After != nil {
		cursor = *request.Params.After
	}
	changed, err := homes.ChangedAfter(ctx, server.homes, personOf(ctx), request.HomeID, cursor)
	if err != nil {
		return nil, err
	}
	changes := contract.GetChanges200JSONResponse{
		People:      []contract.Person{},
		Routines:    []contract.Routine{},
		Completions: []contract.Completion{},
		Cursor:      changed.Cursor,
		// Two people have little data, so it all fits in one answer.
		More: false,
	}
	for _, person := range changed.People {
		changes.People = append(changes.People, contract.Person{ID: person.ID, Name: person.Name})
	}
	for _, routine := range changed.Routines {
		changes.Routines = append(changes.Routines, contract.Routine{
			ID:        routine.ID,
			Name:      routine.Name,
			Category:  contract.Category(routine.Category),
			Date:      types.Date{Time: routine.Date},
			CreatedAt: routine.CreatedAt.UTC(),
		})
	}
	for _, completion := range changed.Completions {
		converted := contract.Completion{
			ID:          completion.ID,
			RoutineID:   completion.RoutineID,
			TaskDate:    types.Date{Time: completion.TaskDate},
			CompletedAt: completion.CompletedAt.UTC(),
			CompletedBy: completion.CompletedBy,
		}
		if completion.UndoneAt != nil {
			undoneAt := completion.UndoneAt.UTC()
			converted.UndoneAt = &undoneAt
		}
		changes.Completions = append(changes.Completions, converted)
	}
	return changes, nil
}
