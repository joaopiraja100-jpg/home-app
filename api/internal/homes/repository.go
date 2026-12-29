package homes

import (
	"context"

	"github.com/google/uuid"
)

// Repository keeps who lives in one home.
type Repository interface {
	HasMember(ctx context.Context, personID uuid.UUID) (bool, error)
}
