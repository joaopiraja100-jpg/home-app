// Package httpapi translates the HTTP contract to the rules. It is the only code that knows HTTP and JSON.
package httpapi

import (
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"net/http"

	"github.com/getkin/kin-openapi/openapi3filter"
	"github.com/getkin/kin-openapi/routers/gorillamux"

	"ourhome.app/api/internal/adapters/httpapi/contract"
	"ourhome.app/api/internal/changes"
	"ourhome.app/api/internal/homes"
	"ourhome.app/api/internal/tasks"
	"ourhome.app/api/internal/unitofwork"
)

// Far more than any change needs.
const maxRequestBytes = 64 << 10

type server struct {
	unitOfWork unitofwork.UnitOfWork
	reader     changes.Reader
}

var _ contract.StrictServerInterface = server{}

// NewHandler answers every route of the contract.
func NewHandler(
	unitOfWork unitofwork.UnitOfWork, reader changes.Reader, identity Identity, logger *slog.Logger,
) (http.Handler, error) {
	routes := contract.HandlerWithOptions(
		contract.NewStrictHandlerWithOptions(server{unitOfWork, reader}, nil, contract.StrictHTTPServerOptions{
			RequestErrorHandlerFunc:  malformed,
			ResponseErrorHandlerFunc: failed,
		}),
		contract.StdHTTPServerOptions{ErrorHandlerFunc: malformed},
	)
	followed, err := followingContract(routes)
	if err != nil {
		return nil, err
	}
	return logged(logger, identity.signedIn(followed)), nil
}

// followingContract refuses what the generated code lets through, such as a missing field or an unknown category.
func followingContract(next http.Handler) (http.Handler, error) {
	document, err := contract.GetSpec()
	if err != nil {
		return nil, fmt.Errorf("reading the contract: %w", err)
	}
	router, err := gorillamux.NewRouter(document)
	if err != nil {
		return nil, fmt.Errorf("reading the contract: %w", err)
	}
	return http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		route, parameters, err := router.FindRoute(request)
		if err != nil {
			response.WriteHeader(http.StatusNotFound)
			return
		}
		entry := entryOf(request.Context())
		entry.route = route.Operation.OperationID
		entry.home = idOnly(parameters["homeId"])
		entry.change = idOnly(request.Header.Get("Idempotency-Key"))

		request.Body = http.MaxBytesReader(response, request.Body, maxRequestBytes)
		err = openapi3filter.ValidateRequest(request.Context(), &openapi3filter.RequestValidationInput{
			Request:    request,
			PathParams: parameters,
			Route:      route,
			// signedIn checked the login before this.
			Options: &openapi3filter.Options{AuthenticationFunc: openapi3filter.NoopAuthenticationFunc},
		})
		if err != nil {
			malformed(response, request, err)
			return
		}
		next.ServeHTTP(response, request)
	}), nil
}

// malformed does not log the error, which can repeat what was sent.
func malformed(response http.ResponseWriter, request *http.Request, _ error) {
	entryOf(request.Context()).outcome = "malformed"
	refuse(response, http.StatusBadRequest, "malformed")
}

// refuse gives the reason, which tells the phone that the answer came from this API and that trying again is useless.
func refuse(response http.ResponseWriter, status int, reason string) {
	response.Header().Set("Content-Type", "application/json")
	response.WriteHeader(status)
	_ = json.NewEncoder(response).Encode(contract.Rejection{Reason: reason})
}

func failed(response http.ResponseWriter, request *http.Request, err error) {
	entry := entryOf(request.Context())
	var rejection tasks.Rejection
	switch {
	case errors.Is(err, homes.ErrNoSuchHome):
		response.WriteHeader(http.StatusNotFound)
	case errors.As(err, &rejection):
		entry.outcome, entry.reason = "rejected", string(rejection)
		refuse(response, http.StatusUnprocessableEntity, string(rejection))
	default:
		entry.err = err
		response.WriteHeader(http.StatusInternalServerError)
	}
}
