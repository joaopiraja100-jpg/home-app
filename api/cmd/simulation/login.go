package main

import (
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/rand"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"time"

	"github.com/go-jose/go-jose/v4"
)

const keyID = "simulation"

// loginProvider signs logins as the real one does, with a key that exists only while it runs.
type loginProvider struct {
	server *httptest.Server
	signer jose.Signer
}

func newLoginProvider() (loginProvider, error) {
	key, err := ecdsa.GenerateKey(elliptic.P256(), rand.Reader)
	if err != nil {
		return loginProvider{}, err
	}
	signer, err := jose.NewSigner(jose.SigningKey{
		Algorithm: jose.ES256,
		Key:       jose.JSONWebKey{Key: key, KeyID: keyID},
	}, nil)
	if err != nil {
		return loginProvider{}, err
	}
	public := jose.JSONWebKeySet{Keys: []jose.JSONWebKey{{Key: key.Public(), KeyID: keyID, Algorithm: string(jose.ES256)}}}
	server := httptest.NewServer(http.HandlerFunc(func(response http.ResponseWriter, _ *http.Request) {
		_ = json.NewEncoder(response).Encode(public)
	}))
	return loginProvider{server, signer}, nil
}

func (provider loginProvider) login(person string) (string, error) {
	claims, err := json.Marshal(map[string]any{
		"iss": provider.server.URL,
		"aud": "authenticated",
		"sub": person,
		"exp": time.Now().Add(time.Hour).Unix(),
	})
	if err != nil {
		return "", err
	}
	signature, err := provider.signer.Sign(claims)
	if err != nil {
		return "", err
	}
	return signature.CompactSerialize()
}
