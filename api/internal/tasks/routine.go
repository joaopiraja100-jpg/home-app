// Package tasks holds what a routine and a completion are, and what their rules need kept.
package tasks

import (
	"time"

	"github.com/google/uuid"
)

// Routine is something that needs doing. For now it happens once, on Date.
type Routine struct {
	ID        uuid.UUID
	Name      string
	Category  string
	Date      time.Time
	CreatedAt time.Time
}
