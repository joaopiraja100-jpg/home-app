# Our own offline sync, merging field by field

The app works offline, so the two phones can change the same thing before either one syncs. We build a small sync of our own (changes queued on the phone and sent one at a time, and what changed downloaded by version) instead of adopting a sync product, because two people and little data do not justify another service.

Conflicts are resolved like this:

- **Different fields of the same record:** both changes are kept.
- **The same field:** the last change to reach the server wins.
- **A deletion and an edit:** the deletion wins.
- **Two completions of the same task:** the one marked first on a phone counts, whatever order they sync in.

## How it works

- **Each action has its own route.** There is no single route that takes any list of changes, so the contract says what each one needs and who may do it.
- **Each change has a key,** created on the phone together with the change and sent in the `Idempotency-Key` header. The change and its key are saved in one transaction, and keys are never deleted, so a change whose answer was lost can be sent again days later.
- **The phone asks what changed since its cursor.** The cursor is the home's version, a number that grows with each change. It is not a date, because clocks disagree and a slow transaction would be skipped.
- **A rejected change leaves the queue.** The phone records why, downloads everything again and goes on with the next one.
- **Without an answer the queue waits,** and continues later in the same order and with the same keys.

The phone syncs when the app opens or returns, after each change, when the connection comes back, and every 10 seconds while the app is open.

## Consequences

- A change carries only the fields that changed, not the whole record.
- Completion order depends on the phones' clocks, so a wrong clock can credit the wrong person. We accept that.
