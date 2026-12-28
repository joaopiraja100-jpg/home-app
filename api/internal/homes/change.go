package homes

import (
	"context"
	"errors"

	"github.com/google/uuid"
)

// ErrNoSuchHome is also the answer for a home that belongs to other people.
var ErrNoSuchHome = errors.New("no such home for this person")

// Change is something a person did on a phone. Its ID was created there, together with the change.
type Change struct {
	ID       uuid.UUID
	HomeID   uuid.UUID
	PersonID uuid.UUID
}

// Apply does the work of a change once, however many times the change arrives. It says whether this was the time.
func Apply(ctx context.Context, homes Homes, change Change, work func(Home) error) (bool, error) {
	if err := allow(ctx, homes, change.PersonID, change.HomeID); err != nil {
		return false, err
	}
	var repeated bool
	err := homes.Change(ctx, change.HomeID, func(home Home) error {
		var err error
		repeated, err = home.WasApplied(ctx, change.ID)
		if err != nil || repeated {
			return err
		}
		if err := work(home); err != nil {
			return err
		}
		return home.SaveChange(ctx, change)
	})
	return err == nil && !repeated, err
}

func allow(ctx context.Context, homes Homes, personID, homeID uuid.UUID) error {
	member, err := homes.IsMember(ctx, personID, homeID)
	if err != nil {
		return err
	}
	if !member {
		return ErrNoSuchHome
	}
	return nil
}
