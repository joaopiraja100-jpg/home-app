// Package usecases decides who may change and see a home, for every subject.
package usecases

import (
	"context"

	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/homes"
)

// ApplyChange does the work of a change once, however many times the change arrives. It says whether this was the time.
func ApplyChange(
	ctx context.Context, repository changes.Repository, change changes.Change, work func(changes.UnitOfWork) error,
) (bool, error) {
	var repeated bool
	err := repository.Change(ctx, change.HomeID, func(unit changes.UnitOfWork) error {
		// Checked here because the person may have left while this change waited for another one.
		member, err := unit.HasMember(ctx, change.PersonID)
		if err != nil {
			return err
		}
		if !member {
			return homes.ErrNoSuchHome
		}
		repeated, err = unit.WasApplied(ctx, change.ID)
		if err != nil || repeated {
			return err
		}
		if err := work(unit); err != nil {
			return err
		}
		return unit.SaveChange(ctx, change)
	})
	return err == nil && !repeated, err
}
