# Initial decisions

Summary of the planning done on 2026-12-26 and 2026-12-27. Input for `/to-spec`. Terms are defined in the [glossary](../GLOSSARY.md).

## Context

- Personal app for two people sharing one home. It will not be published in a store.
- Anyone with the app can register, so data is separated by home from the start, even though only one home is expected in practice. A home never sees another home's data.
- The name shown on the phone is "Nossa Casa".
- The oldest supported version is Android 10.
- The code targets Android and iOS, but only Android is installed for now. iOS-specific code stays isolated.
- The app is available in English (default) and Brazilian Portuguese, following the device language. The users read it in Brazilian Portuguese. Everything else in the project is in English.

## First version

- **Today:** the day's tasks in time order, the person's private ones first, with an icon and colour per category (home, plants, pets, personal).
- **Routines:** list and calendar views, with a category filter.
- **Shopping:** one shared list, with categories and "buy again".
- **Plants:** a profile with photo, species, location, light, watering interval and whether the plant is toxic to pets.
- **Access:** Google login, creating a home, and joining one with an invite code.
- **Pets:** a profile with species and coat colour. Pet care is modelled as routines.

## Later versions

Letters, films and books, and finances are designed in the prototype but are not part of the first version. The bank connection has no design yet.

- **Letters:** a text with an optional photo, delivered now or on a chosen date. It is not a chat. The recipient sees a sealed envelope, and a scheduled letter stays unknown to them until its date. The writer can edit or delete it until it is opened.
- **Films and books:** suggestions with three states (want to, in progress, finished), a rating from each person, and a button that picks one at random.
- **Finances:** the home's money only.
  - Bills are routines with an amount and a due date. Registering a payment creates the expense.
  - Each expense records amount, date, category and who paid. It is split in half, by a custom amount, or not split.
  - The split is chosen per expense. The app remembers the last "half" or "not split" choice for each category.
  - An expense that is not split counts in the monthly total but not in the settlement.
  - A single balance shows who owes whom until it is marked as settled.
  - Finishing the shopping can register an expense.
- **Bank connection:** automatic import, classification and privacy rules, last of all. See [bank connection](bank-connection.md).

## Rules

- A task belongs to anyone by default. Whoever completes it is recorded, and either person can undo it.
- A routine can have an owner. Its reminder goes only to that person, but either person can complete it, unless it repeats the reminder until confirmed.
- A routine is for the home or private. Private is chosen when it is created, by the person who registers it, and belongs to that person.
  - The other person never sees it: not in Today, the list, the calendar or the history, and it raises nothing on their phone. The API does not send it to them.
  - It can become a routine for the home later. The opposite is not possible, because the other person has already seen it.
  - Whoever runs the database can still read it. Private means between the two phones.
- A pet routine can be about one pet or all of them. Archiving a pet stops only the routines about that pet.
- A weekly routine can fall on several weekdays.
- Something done several times a day is registered as separate routines, such as "morning food" and "evening food".
- A monthly routine on a day that a month does not have falls on the last day of that month.
- The time is optional. A task without a time goes at the end of Today and has no reminder.
- Completing early counts for the next scheduled task. Intervals such as watering restart from the day it was done.
- The date of a completion can be corrected to today or an earlier day, and the next date is recalculated.
- "Remind until confirmed" repeats the reminder every 5, 10, 15, 30 or 60 minutes. If the routine has an owner, only the owner can confirm; the other person sees the status.
- Without confirmation, reminders stop at midnight and the day is recorded as "not confirmed".
- Telling the other person about a missing confirmation is off by default, and only the owner can turn it on.
- Lock screen text is discreet ("You have a reminder"), with an option to show the routine name.
- Without an owner, both people get the reminder, and it disappears when one of them completes the task.
- The day turns at midnight in the home's time zone, which is set when the home is created. Reminders follow that time zone even when a person travels.
- A daily task not done by midnight is recorded as "not done", and the new day brings a new one. Tasks of less frequent routines stay overdue until done or skipped, without piling up repeated entries.
- A task can be skipped. The routine moves to its next date and the history shows "skipped".
- Registering a plant creates its watering routine. It appears in Routines, but the interval is edited in the plant's profile. Archiving the plant ends it.
- Shopping items with the same name, ignoring case, become one item, including when both people add them offline.
- Watering intervals count from the last time it was done. Calendar routines keep their scheduled day.
- Editing a routine applies from today onward. Its history never changes.
- Deleting a routine removes it from Today, the list and future days. Past completions stay in the calendar. An undo is offered right after deleting.
- Plants and pets can be archived: they leave the screens and their reminders stop, but the profile and history are kept. Deleting is a separate action, for something registered by mistake.
- A phone that is offline may still ring for a task the other person already completed. An extra reminder is better than a missing one.
- In the calendar, future waterings are forecasts, and daily routines get no marker in the month grid.

## Homes and people

- A home has at most two people, and a person belongs to one home at a time.
- On first access, a person creates a home or enters an invite code.
- An invite code works once, expires after 7 days and can be cancelled. It is shared as text. A link that opens the app is left for later because it needs a domain of our own.
- Someone who already has a home can use an invite. The app warns that they will leave the current one.
- The displayed name and photo come from the Google account, and the name can be changed.
- Leaving a home and deleting an account have no screens in the first version.

## Architecture

- **App:** Kotlin, Compose Multiplatform and Room. Flow: screen, ViewModel, use case, repository, Room. Only the sync talks to the network.
- **API:** our own, in Go, with an OpenAPI contract. The app never reads or writes data in Supabase directly. See [ADR 0001](adr/0001-own-api-with-supabase-as-infrastructure.md).
- **Supabase:** infrastructure only (PostgreSQL, authentication and photo storage), with our own backups.
- **Offline first:** every action is written to the device and added to an outbox.
- **Record IDs:** UUID version 7, created on the phone, so a record has its final ID while offline. PostgreSQL stores them in `uuid` columns. The time inside an ID comes from a phone whose clock may be wrong, so nothing is ordered or decided by it.
- **Our own sync:**
  - changes carry a unique ID, so retries do not create duplicates;
  - each change is applied in one transaction, together with its ID;
  - changes are pulled by version;
  - conflicts are merged field by field, see [ADR 0002](adr/0002-own-offline-sync-with-field-level-merge.md);
  - completions are separate records, and deletions are soft.
- **Events:** a small event log in PostgreSQL runs follow-up work on the server, starting with the push to the other phone. See [ADR 0004](adr/0004-events-in-postgres.md).
- **Reminders:** local alarms on the device, so they work offline. Firebase carries notifications between devices.
- **Login:** Google account. Anyone with the app can register; there is no list of allowed emails, and attempts are limited. A second person joins a home through an invite.
- **Hosting:** Google Cloud Run for the API and the Supabase free plan, moving to a paid plan only if needed. The free plan has no automatic backups, so backups are ours.
- **Backups:** a daily copy of the database in private Google storage, kept for 30 days, and a weekly copy of the photos. Recovery is tested before the app holds real data.
- **Devices:** signing in on a new phone restores everything the old one had sent. A person can use two devices at once.
- **Photos:** one per plant or pet, taken offline if needed, reduced on the device and sent later.
- **Distribution:** Firebase App Distribution, without the Play Store. Check Google's official developer verification rules for Brazil before the first install.
- **Testing:** through the API's HTTP interface with a real PostgreSQL database, and through the app's screens. Coverage is enforced, and Claude checks each change in a simulation with two phones. See [testing](testing.md).
- **Delivery:** pull requests with required checks, automatic publishing of the API, and app versions released when the maintainer decides. The repository is public. See [delivery](delivery.md).
- **Logs and telemetry:** structured logs, traces, diagnostic events and crash reports, without personal content. See [logs and telemetry](observability.md).

## Build order

Vertical slices, starting with "create and complete a task": database, API, sync and a simple screen.

## Open questions

None for the first version.
