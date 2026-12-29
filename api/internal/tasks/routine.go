// Package tasks holds what a routine and a completion are, and what their rules need kept.
package tasks

import (
	"time"

	"github.com/google/uuid"
)

// Category is what a routine is about.
type Category string

// The database keeps these values, so they can never change.
const (
	CategoryHome     Category = "home"
	CategoryPlants   Category = "plants"
	CategoryPets     Category = "pets"
	CategoryPersonal Category = "personal"
)

// Routine is something that needs doing. For now it happens once, on Date.
type Routine struct {
	ID        uuid.UUID
	Name      string
	Category  Category
	Date      time.Time
	CreatedAt time.Time
}
