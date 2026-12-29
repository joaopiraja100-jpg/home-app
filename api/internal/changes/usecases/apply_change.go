// Package usecases decides who may change and see a home, for every subject.
package usecases

import (
	"context"

	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/homes"
	"ourhome.app/api/internal/unitofwork"
)

// ApplyChange does the work of a change once, however many times the change arrives. It says whether this was the time.
func ApplyChange(
	ctx context.Context, unitOfWork unitofwork.UnitOfWork, change changes.Change, work func(unitofwork.Repositories) error,
) (bool, error) {
	var repeated bool
	err := unitOfWork.Run(ctx, change.HomeID, func(repositories unitofwork.Repositories) error {
		// Checked here because the person may have left while this change waited for another one.
		member, err := repositories.Homes().HasMember(ctx, change.PersonID)
		if err != nil {
			return err
		}
		if !member {
			return homes.ErrNoSuchHome
		}
		repeated, err = repositories.Changes().WasApplied(ctx, change.ID)
		if err != nil || repeated {
			return err
		}
		if err := work(repositories); err != nil {
			return err
		}
		return repositories.Changes().Save(ctx, change)
	})
	return err == nil && !repeated, err
}
