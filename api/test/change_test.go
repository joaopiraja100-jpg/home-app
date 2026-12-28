package test

import (
	"context"
	"fmt"
	"net/http"
	"strings"
	"sync"
	"testing"
)

func TestChangeCountsOnceHoweverManyTimesItArrives(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	fern, key := newID(), newID()
	change := request{"POST", "/routines", key, routine(fern, "Water the fern")}
	wantStatus(t, home.marina.send(change), http.StatusNoContent)
	seen := home.caio.everything()

	wantStatus(t, home.marina.send(change), http.StatusNoContent)
	// The key alone identifies a change, whatever comes with it.
	wantStatus(t, home.marina.send(request{"POST", "/routines", key, routine(newID(), "Feed the fern")}), http.StatusNoContent)

	wantEqual(t, home.caio.everything().Routines, []fields{routine(fern, "Water the fern")})
	wantEqual(t, home.caio.changesAfter(seen.Cursor).Routines, []fields{})
}

func TestSameChangeArrivingAtTheSameTimeCountsOnce(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	key := newID()
	var sending sync.WaitGroup
	for range 20 {
		sending.Go(func() {
			answer := home.marina.send(request{"POST", "/routines", key, routine(newID(), "Water the fern")})
			if answer.status != http.StatusNoContent {
				t.Errorf("got status %d", answer.status)
			}
		})
	}
	sending.Wait()

	wantEqual(t, len(home.caio.everything().Routines), 1)
}

func TestTheSameKeyInAnotherHomeIsAnotherChange(t *testing.T) {
	t.Parallel()
	home, other := newHome(t), newHome(t)
	key := newID()

	wantStatus(t, home.marina.send(request{"POST", "/routines", key, routine(newID(), "Water the fern")}), http.StatusNoContent)
	wantStatus(t, other.marina.send(request{"POST", "/routines", key, routine(newID(), "Water the fern")}), http.StatusNoContent)

	wantEqual(t, len(other.caio.everything().Routines), 1)
}

// The database fails after the routine was saved and before the change was. Its message repeats what it was given.
func TestFailureKeepsNothingAndTheChangeCanBeSentAgain(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	key := newID()
	name := strings.ReplaceAll(key, "-", "")
	run := func(statement string) {
		t.Helper()
		if _, err := database.Exec(context.Background(), statement); err != nil {
			t.Fatal(err)
		}
	}
	run(`CREATE FUNCTION fail_` + name + `() RETURNS trigger LANGUAGE plpgsql AS
		$$ BEGIN RAISE EXCEPTION 'could not water the fern' USING ERRCODE = 'disk_full'; END $$`)
	run(`CREATE TRIGGER fail_` + name + ` BEFORE INSERT ON applied_change
		FOR EACH ROW WHEN (NEW.id = '` + key + `') EXECUTE FUNCTION fail_` + name + `()`)
	change := request{"POST", "/routines", key, routine(newID(), "Water the fern")}

	wantStatus(t, home.marina.send(change), http.StatusInternalServerError)
	wantEqual(t, len(home.caio.everything().Routines), 0)
	lines := logsOf(t, key)
	if len(lines) != 1 || !strings.Contains(fmt.Sprint(lines[0]["error"]), "53100") {
		t.Errorf("the log does not say what failed: %v", lines)
	}

	run(`DROP FUNCTION fail_` + name + `() CASCADE`)
	wantStatus(t, home.marina.send(change), http.StatusNoContent)
	wantEqual(t, len(home.caio.everything().Routines), 1)
}

func TestTwoPhonesAtOnceMissNothing(t *testing.T) {
	t.Parallel()
	home := newHome(t)
	const each = 60
	var sending, receiving sync.WaitGroup
	sent := make(chan struct{})
	seen := [2]map[any]int{{}, {}}
	for index, phone := range []phone{home.marina, home.caio} {
		sending.Go(func() {
			for range each {
				phone.addRoutine("Water the fern")
			}
		})
		receiving.Go(func() {
			var cursor int64
			for last := false; ; {
				received := phone.changesAfter(cursor)
				cursor = received.Cursor
				for _, routine := range received.Routines {
					seen[index][routine["id"]]++
				}
				if last {
					return
				}
				select {
				case <-sent:
					last = true
				default:
				}
			}
		})
	}
	sending.Wait()
	close(sent)
	receiving.Wait()

	for _, routines := range seen {
		wantEqual(t, len(routines), 2*each)
		for id, times := range routines {
			if times != 1 {
				t.Errorf("routine %v arrived %d times", id, times)
			}
		}
	}
}
