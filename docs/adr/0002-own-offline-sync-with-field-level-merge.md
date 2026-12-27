# Our own offline sync, merging field by field

The app works offline, so the two phones can change the same thing before either one syncs. We build a small sync of our own (an outbox on the device, batches applied in one transaction, changes pulled by version) instead of adopting a sync product, because two people and little data do not justify another service.

Conflicts are resolved like this:

- **Different fields of the same record:** both changes are kept.
- **The same field:** the last change to reach the server wins.
- **A deletion and an edit:** the deletion wins.
- **Two completions of the same task:** the one marked first on a phone counts, whatever order they sync in.

## Consequences

- An operation carries only the fields that changed, not the whole record.
- Completion order depends on the phones' clocks, so a wrong clock can credit the wrong person. We accept that.
