package test

import "testing"

func TestCompletionReachesTheOtherPhone(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	fern := home.marina.addRoutine("Water the fern")
	completed := home.marina.complete(fern, "2026-12-26T11:12:00Z")

	received := home.caio.everything()

	wantEqual(t, received.Routines, []fields{routine(fern, "Water the fern")})
	want := completion(completed, fern, "2026-12-26T11:12:00Z")
	want["completedBy"] = home.marina.person
	wantEqual(t, received.Completions, []fields{want})
	wantEqual(t, received.People, []fields{{"id": home.caio.person, "name": "Caio"}, {"id": home.marina.person, "name": "Marina"}})
}

func TestAddingWhatAlreadyExistsChangesNothing(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	fern := home.marina.addRoutine("Water the fern")
	completed := home.marina.complete(fern, "2026-12-26T11:12:00Z")

	home.caio.change("/routines", routine(fern, "Another name"))
	home.caio.change("/completions", completion(completed, fern, "2026-12-26T18:00:00Z"))

	received := home.caio.everything()
	wantEqual(t, received.Routines, []fields{routine(fern, "Water the fern")})
	wantEqual(t, received.Completions[0]["completedAt"], "2026-12-26T11:12:00Z")
	wantEqual(t, received.Completions[0]["completedBy"], home.marina.person)
}

func TestBothCompletionsOfTheSameTaskAreKept(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	fern := home.marina.addRoutine("Water the fern")

	home.caio.complete(fern, "2026-12-26T11:30:00Z")
	home.marina.complete(fern, "2026-12-26T11:12:00Z")

	received := home.caio.everything().Completions
	wantEqual(t, len(received), 2)
	wantEqual(t, []any{received[0]["completedBy"], received[0]["completedAt"]}, []any{home.caio.person, "2026-12-26T11:30:00Z"})
	wantEqual(t, []any{received[1]["completedBy"], received[1]["completedAt"]}, []any{home.marina.person, "2026-12-26T11:12:00Z"})
}

func TestUndoneCompletionStaysUndone(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	fern := home.marina.addRoutine("Water the fern")
	completed := home.marina.complete(fern, "2026-12-26T11:12:00Z")
	seen := home.marina.everything()

	home.caio.change("/completions/"+completed+"/undo", fields{"undoneAt": "2026-12-26T12:00:00Z"})
	wantEqual(t, home.marina.changesAfter(seen.Cursor).Completions[0]["undoneAt"], "2026-12-26T12:00:00Z")

	home.marina.change("/completions/"+completed+"/undo", fields{"undoneAt": "2026-12-26T13:00:00Z"})
	home.marina.change("/completions", completion(completed, fern, "2026-12-26T11:12:00Z"))
	received := home.marina.everything().Completions
	wantEqual(t, len(received), 1)
	wantEqual(t, received[0]["undoneAt"], "2026-12-26T12:00:00Z")
}
