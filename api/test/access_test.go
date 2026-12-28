package test

import (
	"net/http"
	"testing"
	"time"
)

func TestAnotherHomeAnswersLikeOneThatDoesNotExist(t *testing.T) {
	t.Parallel()
	home, other := newHome(t), newHome(t)
	fern := other.marina.addRoutine("Water the fern")
	completed := other.marina.complete(fern, "2026-12-26T11:12:00Z")
	before := other.marina.everything()

	intruder, lost := home.marina, home.marina
	intruder.home, lost.home = other.id, newID()
	for _, request := range []request{
		{method: "GET", path: "/changes"},
		{"POST", "/routines", newID(), routine(newID(), "Feed the fern")},
		{"POST", "/completions", newID(), completion(newID(), fern, "2026-12-26T11:12:00Z")},
		{"POST", "/completions/" + completed + "/undo", newID(), fields{"undoneAt": "2026-12-26T12:00:00Z"}},
	} {
		theirs, missing := intruder.send(request), lost.send(request)
		wantStatus(t, theirs, http.StatusNotFound)
		wantEqual(t, []any{theirs.status, theirs.body}, []any{missing.status, missing.body})
	}
	wantEqual(t, other.marina.everything(), before)
}

func TestOnlyAValidLoginIsAccepted(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	person, later := home.marina.person, time.Now().Add(time.Hour).Unix()
	for name, login := range map[string]string{
		"none":             "",
		"not a login":      "fern",
		"expired":          login(person, time.Now().Add(-time.Minute)),
		"another issuer":   signed(map[string]any{"iss": "https://other.test", "aud": "authenticated", "sub": person, "exp": later}),
		"another audience": signed(map[string]any{"iss": issuer, "aud": "anon", "sub": person, "exp": later}),
		"no person":        signed(map[string]any{"iss": issuer, "aud": "authenticated", "sub": "fern", "exp": later}),
		"changed":          home.marina.login[:len(home.marina.login)-6] + "AAAAAA",
	} {
		phone := home.marina
		phone.login = login
		if answer := phone.send(request{method: "GET", path: "/changes"}); answer.status != http.StatusUnauthorized {
			t.Errorf("%s: got status %d", name, answer.status)
		}
	}
}
