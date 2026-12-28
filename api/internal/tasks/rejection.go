package tasks

// Rejection is why a change can never be applied, so that sending it again is useless.
type Rejection string

func (rejection Rejection) Error() string { return string(rejection) }

// The reasons are part of the contract with the phones and appear in the logs.
const (
	RoutineNotFound    Rejection = "routine_not_found"
	RoutineNameInvalid Rejection = "routine_name_invalid"
	CompletionNotFound Rejection = "completion_not_found"
)
