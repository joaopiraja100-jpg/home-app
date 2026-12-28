package tasks

import (
	"time"

	"github.com/google/uuid"
)

// Completion records that a task was done. The task is the routine on TaskDate.
type Completion struct {
	ID          uuid.UUID
	RoutineID   uuid.UUID
	TaskDate    time.Time
	CompletedAt time.Time
	CompletedBy uuid.UUID
	UndoneAt    *time.Time
}
