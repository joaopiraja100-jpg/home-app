package httpapi

import (
	"context"
	"errors"
	"net/http"
	"strings"
	"time"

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

// How long a request waits for the keys. It is shorter than what a phone waits for an answer.
const keysTimeout = 5 * time.Second

// loginKeys checks the signature of one login, and remembers if the keys to do it could not be fetched.
// The verifier turns every error into text, so this is the only place that can tell that from a wrong signature.
type loginKeys struct {
	oidc.KeySet
	unavailable error
}

func (keys *loginKeys) VerifySignature(ctx context.Context, login string) ([]byte, error) {
	content, err := keys.KeySet.VerifySignature(ctx, login)
	// Only a failure to fetch the keys has another error inside.
	if errors.Unwrap(err) != nil {
		keys.unavailable = err
	}
	return content, err
}

func (identity Identity) signedIn(next http.Handler) http.Handler {
	fetching := oidc.ClientContext(context.Background(), &http.Client{Timeout: keysTimeout})
	published := oidc.NewRemoteKeySet(fetching, identity.KeysURL)
	config := &oidc.Config{ClientID: "authenticated", SupportedSigningAlgs: []string{oidc.ES256}}
	return http.HandlerFunc(func(response http.ResponseWriter, request *http.Request) {
		login, _ := strings.CutPrefix(request.Header.Get("Authorization"), "Bearer ")
		keys := &loginKeys{KeySet: published}
		token, err := oidc.NewVerifier(identity.Issuer, keys, config).Verify(request.Context(), login)
		if keys.unavailable != nil {
			// Not 401, or the phone would renew a login that may be valid.
			entryOf(request.Context()).err = keys.unavailable
			response.WriteHeader(http.StatusServiceUnavailable)
			return
		}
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
