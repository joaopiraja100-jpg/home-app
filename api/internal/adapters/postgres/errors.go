package postgres

import (
	"errors"
	"fmt"

	"github.com/jackc/pgx/v5/pgconn"
)

// withoutContent keeps what helps to find the cause. The message of a database error can repeat
// what a person typed, and errors go to the logs.
func withoutContent(err error) error {
	var failure *pgconn.PgError
	if !errors.As(err, &failure) {
		return err
	}
	return fmt.Errorf("postgres error %s, table %q, constraint %q", failure.Code, failure.TableName, failure.ConstraintName)
}
