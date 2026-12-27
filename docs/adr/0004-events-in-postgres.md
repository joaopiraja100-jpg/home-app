# Events in PostgreSQL instead of a message broker

Some work has to happen on the server after a change is saved, such as telling the other phone. If the API simply did it after saving, a failure would lose it. A broker such as Kafka solves that but is far too much for two people, so we keep a small event log in the PostgreSQL database we already have.

- A change and its event are written in the same transaction: either both exist or neither does.
- An event holds its position, type, record ID, operation ID, originating device and time. It never holds text a person typed.
- Positions are numbered per home, and a home's changes are applied one at a time. A single shared counter would let a reader skip an event whose transaction finished late.
- Each consumer remembers the last position it finished in each home. An event may be delivered more than once, so repeating it must be harmless.
- Events are processed right after the change is saved, before the request ends, because Cloud Run does not guarantee processing time after that. A scheduled call every few minutes retries what failed.
- An event that keeps failing is set aside after a limited number of attempts, so that it does not block the rest, and raises an alert.
- Processed events are deleted after 30 days.

The first version has one consumer: the push that tells the home's other devices to sync. Others are added with the feature that needs them, such as removing replaced photos, delivering scheduled letters and processing bank transactions.

## What does not use events

- **Copying data between phones:** each phone asks for what changed since its last version.
- **Reminders:** they are alarms on the phone and work offline.
- **Changes that must happen together:** they share one transaction, such as paying a bill and recording the expense.
