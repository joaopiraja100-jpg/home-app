package test

import (
	"net/http"
	"strings"
	"testing"
)

func TestRejectedChangeDoesNotHoldBackTheOthers(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	fern, completed, key := newID(), newID(), newID()
	early := request{"POST", "/completions", key, completion(completed, fern, "2026-12-26T11:12:00Z")}

	rejected := home.marina.send(early)
	wantStatus(t, rejected, http.StatusUnprocessableEntity)
	wantEqual(t, strings.TrimSpace(rejected.body), `{"reason":"routine_not_found"}`)
	home.marina.change("/routines", routine(fern, "Water the fern"))
	wantEqual(t, len(home.caio.everything().Completions), 0)

	// Nothing was applied the first time, so the same key still counts.
	wantStatus(t, home.marina.send(early), http.StatusNoContent)
	wantEqual(t, len(home.caio.everything().Completions), 1)
}

func TestChangesThatCanNeverBeApplied(t *testing.T) {
	t.Parallel()
	home, other := newHome(t), newHome(t)
	theirs := other.marina.addRoutine("Feed the fern")
	theirCompletion := other.marina.complete(theirs, "2026-12-26T11:12:00Z")
	undo := fields{"undoneAt": "2026-12-26T12:00:00Z"}

	for _, test := range []struct {
		name, path string
		body       fields
		reason     string
	}{
		{"a completion of another home's routine", "/completions", completion(newID(), theirs, "2026-12-26T11:12:00Z"), "routine_not_found"},
		{"undoing a completion that does not exist", "/completions/" + newID() + "/undo", undo, "completion_not_found"},
		{"undoing another home's completion", "/completions/" + theirCompletion + "/undo", undo, "completion_not_found"},
		{"a routine with a blank name", "/routines", routine(newID(), " \t"), "routine_name_invalid"},
		{"a name with the character zero", "/routines", routine(newID(), "Fern\x00"), "routine_name_invalid"},
	} {
		answer := home.marina.send(request{"POST", test.path, newID(), test.body})
		if answer.status != http.StatusUnprocessableEntity || !strings.Contains(answer.body, `"`+test.reason+`"`) {
			t.Errorf("%s: got %d %s", test.name, answer.status, answer.body)
		}
	}
	received := home.caio.everything()
	wantEqual(t, len(received.Routines)+len(received.Completions), 0)
	wantEqual(t, other.marina.everything().Completions[0]["undoneAt"], nil)
}

func TestRequestsThatDoNotFollowTheContract(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	without := func(field string) fields {
		body := routine(newID(), "Water the fern")
		delete(body, field)
		return body
	}
	with := func(field, value string) fields {
		body := routine(newID(), "Water the fern")
		body[field] = value
		return body
	}
	for name, request := range map[string]request{
		"no key":              {"POST", "/routines", "", routine(newID(), "Water the fern")},
		"a key that is no ID": {"POST", "/routines", "fern", routine(newID(), "Water the fern")},
		"broken JSON":         {"POST", "/routines", newID(), `{"name": "Water the fern`},
		"no body":             {"POST", "/routines", newID(), nil},
		"no ID":               {"POST", "/routines", newID(), without("id")},
		"no date":             {"POST", "/routines", newID(), without("date")},
		"an empty name":       {"POST", "/routines", newID(), with("name", "")},
		"an unknown category": {"POST", "/routines", newID(), with("category", "ferns")},
		"a wrong date":        {"POST", "/routines", newID(), with("date", "2026-02-30")},
		"a huge name":         {"POST", "/routines", newID(), with("name", strings.Repeat("fern", 50_000))},
		"a negative cursor":   {"GET", "/changes?after=-1", "", nil},
		"a cursor of text":    {"GET", "/changes?after=fern", "", nil},
	} {
		answer := home.marina.send(request)
		if answer.status != http.StatusBadRequest {
			t.Errorf("%s: got status %d", name, answer.status)
		}
		// Without it the phone cannot tell this answer from one that something in between gave.
		if reason := answer.reason(); reason != "malformed" {
			t.Errorf("%s: got reason %q", name, reason)
		}
	}
	wantEqual(t, len(home.marina.everything().Routines), 0)
}
