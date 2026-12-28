package postgres

import (
	"context"
	"errors"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"ourhome.app/api/internal/adapters/postgres/queries"
	"ourhome.app/api/internal/tasks"
)

func (home home) Routine(ctx context.Context, id uuid.UUID) (*tasks.Routine, error) {
	row, err := home.queries.Routine(ctx, queries.RoutineParams{HomeID: home.id, ID: id})
	return found(row, err, toRoutine)
}

func (home home) SaveRoutine(ctx context.Context, routine tasks.Routine) error {
	return home.queries.SaveRoutine(ctx, queries.SaveRoutineParams{
		HomeID:    home.id,
		ID:        routine.ID,
		Name:      routine.Name,
		Category:  routine.Category,
		Date:      routine.Date,
		CreatedAt: routine.CreatedAt,
		Version:   home.version,
	})
}

func (home home) Completion(ctx context.Context, id uuid.UUID) (*tasks.Completion, error) {
	row, err := home.queries.Completion(ctx, queries.CompletionParams{HomeID: home.id, ID: id})
	return found(row, err, toCompletion)
}

func (home home) SaveCompletion(ctx context.Context, completion tasks.Completion) error {
	return home.queries.SaveCompletion(ctx, queries.SaveCompletionParams{
		HomeID:      home.id,
		ID:          completion.ID,
		RoutineID:   completion.RoutineID,
		TaskDate:    completion.TaskDate,
		CompletedAt: completion.CompletedAt,
		CompletedBy: completion.CompletedBy,
		UndoneAt:    completion.UndoneAt,
		Version:     home.version,
	})
}

// found is nil when there is no row.
func found[Row, Record any](row Row, err error, convert func(Row) Record) (*Record, error) {
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	record := convert(row)
	return &record, nil
}

func toRoutine(row queries.Routine) tasks.Routine {
	return tasks.Routine{ID: row.ID, Name: row.Name, Category: row.Category, Date: row.Date, CreatedAt: row.CreatedAt}
}

func toCompletion(row queries.Completion) tasks.Completion {
	return tasks.Completion{
		ID:          row.ID,
		RoutineID:   row.RoutineID,
		TaskDate:    row.TaskDate,
		CompletedAt: row.CompletedAt,
		CompletedBy: row.CompletedBy,
		UndoneAt:    row.UndoneAt,
	}
}
