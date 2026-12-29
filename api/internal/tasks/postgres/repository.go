// Package postgres keeps routines and completions in PostgreSQL.
package postgres

import (
	"context"
	"errors"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"ourhome.app/api/internal/tasks"
	"ourhome.app/api/internal/tasks/postgres/queries"
)

// Repository implements tasks.Repository for one home, inside the transaction of one change.
type Repository struct {
	queries *queries.Queries
	homeID  uuid.UUID
	version int64
}

var _ tasks.Repository = Repository{}

// NewRepository saves rows with the version that the change gave the home.
func NewRepository(transaction pgx.Tx, homeID uuid.UUID, version int64) Repository {
	return Repository{queries.New(transaction), homeID, version}
}

// Routine is nil when the home has no such routine.
func (repository Repository) Routine(ctx context.Context, id uuid.UUID) (*tasks.Routine, error) {
	row, err := repository.queries.Routine(ctx, queries.RoutineParams{HomeID: repository.homeID, ID: id})
	return found(row, err, toRoutine)
}

// SaveRoutine adds the routine.
func (repository Repository) SaveRoutine(ctx context.Context, routine tasks.Routine) error {
	return repository.queries.SaveRoutine(ctx, queries.SaveRoutineParams{
		HomeID:    repository.homeID,
		ID:        routine.ID,
		Name:      routine.Name,
		Category:  string(routine.Category),
		Date:      routine.Date,
		CreatedAt: routine.CreatedAt,
		Version:   repository.version,
	})
}

// Completion is nil when the home has no such completion.
func (repository Repository) Completion(ctx context.Context, id uuid.UUID) (*tasks.Completion, error) {
	row, err := repository.queries.Completion(ctx, queries.CompletionParams{HomeID: repository.homeID, ID: id})
	return found(row, err, toCompletion)
}

// SaveCompletion adds the completion, or replaces all of it.
func (repository Repository) SaveCompletion(ctx context.Context, completion tasks.Completion) error {
	return repository.queries.SaveCompletion(ctx, queries.SaveCompletionParams{
		HomeID:      repository.homeID,
		ID:          completion.ID,
		RoutineID:   completion.RoutineID,
		TaskDate:    completion.TaskDate,
		CompletedAt: completion.CompletedAt,
		CompletedBy: completion.CompletedBy,
		UndoneAt:    completion.UndoneAt,
		Version:     repository.version,
	})
}

// RoutinesAfter has the routines that changed after the cursor, oldest change first.
func RoutinesAfter(ctx context.Context, transaction pgx.Tx, homeID uuid.UUID, cursor int64) ([]tasks.Routine, error) {
	rows, err := queries.New(transaction).RoutinesAfter(ctx, queries.RoutinesAfterParams{HomeID: homeID, Cursor: cursor})
	return all(rows, err, toRoutine)
}

// CompletionsAfter has the completions that changed after the cursor, oldest change first.
func CompletionsAfter(ctx context.Context, transaction pgx.Tx, homeID uuid.UUID, cursor int64) ([]tasks.Completion, error) {
	rows, err := queries.New(transaction).CompletionsAfter(ctx, queries.CompletionsAfterParams{HomeID: homeID, Cursor: cursor})
	return all(rows, err, toCompletion)
}

func all[Row, Record any](rows []Row, err error, convert func(Row) Record) ([]Record, error) {
	if err != nil {
		return nil, err
	}
	records := make([]Record, 0, len(rows))
	for _, row := range rows {
		records = append(records, convert(row))
	}
	return records, nil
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
	return tasks.Routine{
		ID:        row.ID,
		Name:      row.Name,
		Category:  tasks.Category(row.Category),
		Date:      row.Date,
		CreatedAt: row.CreatedAt,
	}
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
