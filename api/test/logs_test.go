package test

import (
	"encoding/json"
	"net/http"
	"strings"
	"testing"
)

// logsOf has the lines about one change, in order.
func logsOf(t *testing.T, key string) []fields {
	t.Helper()
	var found []fields
	for line := range strings.Lines(logs.String()) {
		var entry fields
		if err := json.Unmarshal([]byte(line), &entry); err != nil {
			t.Fatal(err)
		}
		if entry["change"] == key {
			found = append(found, entry)
		}
	}
	return found
}

func TestChangeCanBeFollowedInTheLogs(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	added, rejected := newID(), newID()
	change := request{"POST", "/routines", added, routine(newID(), "Water the fern")}
	home.marina.send(change)
	home.marina.send(change)
	home.caio.send(request{"POST", "/completions", rejected, completion(newID(), newID(), "2026-12-26T11:12:00Z")})

	lines := logsOf(t, added)
	wantEqual(t, len(lines), 2)
	for index, outcome := range []string{"applied", "repeated"} {
		line := lines[index]
		wantEqual(t, []any{line["route"], line["status"], line["outcome"], line["home"], line["person"]},
			[]any{"AddRoutine", http.StatusNoContent, outcome, home.id, home.marina.person})
	}
	lines = logsOf(t, rejected)
	wantEqual(t, len(lines), 1)
	wantEqual(t, []any{lines[0]["status"], lines[0]["outcome"], lines[0]["reason"]},
		[]any{http.StatusUnprocessableEntity, "rejected", "routine_not_found"})
}

// The phone gives up on these changes, so the log has to say which ones they were, but not what they had.
func TestMalformedChangeCanBeFoundInTheLogs(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	key := newID()
	body := routine(newID(), "Water the fern")
	body["category"] = "ferns"

	wantStatus(t, home.marina.send(request{"POST", "/routines", key, body}), http.StatusBadRequest)

	lines := logsOf(t, key)
	wantEqual(t, len(lines), 1)
	wantEqual(t, []any{lines[0]["route"], lines[0]["status"], lines[0]["outcome"], lines[0]["home"], lines[0]["person"]},
		[]any{"AddRoutine", http.StatusBadRequest, "malformed", home.id, home.marina.person})
}
