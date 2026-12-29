// Package postgres keeps in PostgreSQL who lives in each home.
package postgres

import (
	"context"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"

	"ourhome.app/api/internal/homes"
	"ourhome.app/api/internal/homes/postgres/queries"
)

// Repository implements homes.Repository for one home, inside the transaction of one change.
type Repository struct {
	queries *queries.Queries
	homeID  uuid.UUID
}

var _ homes.Repository = Repository{}

// NewRepository works inside the transaction.
func NewRepository(transaction pgx.Tx, homeID uuid.UUID) Repository {
	return Repository{queries.New(transaction), homeID}
}

// HasMember says whether the person lives in the home.
func (repository Repository) HasMember(ctx context.Context, personID uuid.UUID) (bool, error) {
	return repository.queries.HasMember(ctx, queries.HasMemberParams{HomeID: repository.homeID, PersonID: personID})
}

// PeopleOf has everyone in the home, by name.
func PeopleOf(ctx context.Context, transaction pgx.Tx, homeID uuid.UUID) ([]homes.Person, error) {
	rows, err := queries.New(transaction).PeopleOf(ctx, homeID)
	if err != nil {
		return nil, err
	}
	people := make([]homes.Person, 0, len(rows))
	for _, row := range rows {
		people = append(people, homes.Person{ID: row.ID, Name: row.Name})
	}
	return people, nil
}
