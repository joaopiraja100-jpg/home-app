// Package usecases has one function for each thing a person does with tasks.
package usecases

import (
	"context"
	"strings"

	"ourhome.app/api/internal/tasks"
)

// AddRoutine changes nothing when the routine exists.
func AddRoutine(ctx context.Context, repository tasks.Repository, routine tasks.Routine) error {
	// The character zero is not text: a phone cannot show it, and not every place can keep it.
	if strings.TrimSpace(routine.Name) == "" || strings.ContainsRune(routine.Name, 0) {
		return tasks.RoutineNameInvalid
	}
	existing, err := repository.Routine(ctx, routine.ID)
	if err != nil || existing != nil {
		return err
	}
	return repository.SaveRoutine(ctx, routine)
}
