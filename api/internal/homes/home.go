// Package homes holds who lives in a home.
package homes

import (
	"errors"

	"github.com/google/uuid"
)

// ErrNoSuchHome is also the answer for a home that belongs to other people.
var ErrNoSuchHome = errors.New("no such home for this person")

// Person is someone who belongs to a home.
type Person struct {
	ID   uuid.UUID
	Name string
}
