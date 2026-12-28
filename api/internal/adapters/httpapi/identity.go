package httpapi

import (
	"context"
	"net/http"
	"strings"

	"github.com/coreos/go-oidc/v3/oidc"
	"github.com/google/uuid"
)

// Identity says who signs the logins that the API accepts.
type Identity struct {
	Issuer  string
	KeysURL string
}

type personKey struct{}

// personOf is only called behind signedIn.
func personOf(ctx context.Context) uuid.UUID {
	return ctx.Value(personKey{}).(uuid.UUID)
}

func (identity Identity) signedIn(next http.Handler) http.Handler {
	verifier := oidc.NewVerifier(
		identity.Issuer,
		oidc.NewRemoteKeySet(context.Background(), identity.KeysURL),
		&oidc.Config{ClientID: "authenticated", SupportedSigningAlgs: []string{oidc.ES256}},
	)
	return http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		login, _ := strings.CutPrefix(request.Header.Get("Authorization"), "Bearer ")
		token, err := verifier.Verify(request.Context(), login)
		if err != nil {
			response.WriteHeader(http.StatusUnauthorized)
			return
		}
		person, err := uuid.Parse(token.Subject)
		if err != nil {
			response.WriteHeader(http.StatusUnauthorized)
			return
		}
		entryOf(request.Context()).person = person.String()
		next.ServeHTTP(response, request.WithContext(context.WithValue(request.Context(), personKey{}, person)))
	})
}
