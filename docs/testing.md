# Testing

How we know a change works. Agreed on 2026-12-27. Nothing here is built yet; the first ticket sets it up.

## Where tests attach

Tests check behaviour from the outside, at two points only. Internal modules can change without breaking them.

1. **API:** tests send HTTP requests, as the app would, to the real API with a real PostgreSQL database.
2. **App:** tests perform a person's actions on the real screens and check what the screens show, with the real local database and a fake server that follows the OpenAPI contract.

Do not add tests that call internal functions directly. If a rule has many cases, such as repeat dates, run the cases as a table through one of the two points.

## Coverage

- Measured on every pull request, separately for the API and the app. The report is kept with the run.
- The build fails when line coverage is below **80%** in either one.
- The code that decides repeat dates, reminders, permissions between homes, and sync merging needs **90%** line coverage.
- Generated code and the thin code that calls Android or Google services are left out of the count. Each exclusion is listed in one place with its reason.
- Coverage shows what was never run. It does not show that a rule was checked, so never write a test only to raise the number.

## Simulation

The simulation runs the whole product without a phone: the real API, a real PostgreSQL database and two copies of the app, one for each person. See [ADR 0003](adr/0003-desktop-build-for-simulation.md).

It can:

- set the date, time and time zone, and jump forward, for example past midnight;
- take each app offline and back online;
- close and reopen an app, keeping its data;
- show which reminders and notifications each phone would have raised, and when;
- save a screenshot after each step, in Brazilian Portuguese or English;
- collect the logs of the API and both apps.

Google login, photo storage and push delivery are replaced by local stand-ins. The API reaches them through configuration, so it has no special test mode and no login bypass.

Scenarios are kept in the repository and also run on every pull request. They start small, with the main flow of each feature.

## Every change made by Claude

Before saying that a change works, Claude:

1. runs the tests and the coverage check;
2. runs the simulation for the behaviour that changed, adding or updating a scenario when none covers it;
3. looks at the screenshots, compares them with the prototype and reads the visible text;
4. reads the logs of that run and looks for errors and personal data;
5. reports what was run, what was seen, and what could not be checked.

A bug is first reproduced in a test or scenario that fails, then fixed.

Changes that cannot affect a running app, such as documentation, skip the simulation. Say so in the report.

## What the simulation cannot show

The simulation does not run Android itself. Two other checks cover that:

- **Android emulator, on GitHub Actions:** installing and opening the app, updating it over an older database, scheduling a reminder and showing it on the lock screen. Claude Code cloud sessions cannot run an emulator at a useful speed.
- **Real phones, before each version we install:** a reminder with the phone locked and idle, a reminder after a restart, a notification with the app closed, Google login, and taking a photo. This list is done by a person.

## What was tried in a cloud session

On 2026-12-27, a throwaway project showed that a Claude Code cloud session can:

- open a Compose desktop screen without a monitor, click a button, save the change with Room and take a screenshot;
- measure and enforce line coverage with Kover;
- run a local PostgreSQL 16 server, already installed there.

Not tried yet: two apps running against the real API, building the Android app, and the emulator on GitHub Actions.

Two settings are needed there:

- the environment must allow `dl.google.com`, which serves the Android libraries;
- Maven Central refused some downloads for too many requests, so Gradle should look first in Google's mirror, `https://maven-central.storage-download.googleapis.com/maven2/`.
