# Initial decisions

Summary of the planning done on 2026-12-26 and 2026-12-27. Input for `/grill-with-docs` and `/to-spec`.

## Context

- Private app for two people sharing one home. It will not be published or support several homes.
- The code targets Android and iOS, but only Android is installed for now. iOS-specific code stays isolated.
- The app is available in English (default) and Brazilian Portuguese, following the device language. The users read it in Brazilian Portuguese. Everything else in the project is in English.

## First version

- **Today:** the day's tasks in time order, with an icon and colour per category (home, plants, pets, personal).
- **Routines:** list and calendar views, with a category filter.
- **Shopping:** one shared list, with categories and "buy again".
- **Plants:** a profile with photo, species, location, light, watering interval and whether the plant is toxic to pets.
- **Pets:** a profile with species and coat colour. Pet care is modelled as routines.

## Later versions

These areas are designed in the prototype but are not part of the first version.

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
- A routine can have an owner. Its reminder goes only to that person.
- "Remind until confirmed" repeats the reminder every 5, 10, 15, 30 or 60 minutes. If the routine has an owner, only the owner can confirm; the other person sees the status.
- Without confirmation, reminders stop at midnight and the day is recorded as "not confirmed".
- Telling the other person about a missing confirmation is off by default, and only the owner can turn it on.
- Lock screen text is discreet ("You have a reminder"), with an option to show the routine name.
- Without an owner, both people get the reminder, and it disappears when one of them completes the task.
- An overdue routine stays in Today and does not pile up repeated entries.
- Watering intervals count from the last time it was done. Calendar routines keep their scheduled day.
- In the calendar, future waterings are forecasts, and daily routines get no marker in the month grid.

## Architecture

- **App:** Kotlin, Compose Multiplatform and Room. Flow: screen, ViewModel, repository, Room. Only the synchroniser talks to the network.
- **API:** our own, in Go, with an OpenAPI contract. The app never reads or writes data in Supabase directly.
- **Supabase:** infrastructure only (PostgreSQL, authentication and photo storage), with our own backups.
- **Offline first:** every action is written to the device and added to an outbox.
- **Our own sync:**
  - operations carry a unique ID, so retries do not create duplicates;
  - each batch is applied in one transaction;
  - changes are pulled by version;
  - on conflict, the last write to reach the server wins;
  - completions are separate records, and deletions are soft.
- **Reminders:** local alarms on the device, so they work offline. Firebase carries notifications between devices.
- **Testing:** sync is tested against a real PostgreSQL database.

## Build order

Vertical slices, starting with "create and complete a task": database, API, sync and a simple screen.

## Open questions

- Navigation: which areas get their own tab (see [design](design.md)).
- Login, and how the second person joins the home.
- Editing and deleting routines, plants and pets.
- Details of sync conflicts.
- API hosting (suggested: Google Cloud Run) and the backup routine.
