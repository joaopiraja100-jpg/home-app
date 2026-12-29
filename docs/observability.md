# Logs and telemetry

Agreed on 2026-12-27. Part of the first version, because problems with sync and reminders happen on a phone, often offline, and leave no other trace.

It must answer three questions: did the reminder ring, did the change reach the other phone, and what failed?

## What we collect

| Source | What | Where it goes |
|---|---|---|
| API | One structured log line per request: route, status, duration, device ID, home ID and trace ID. Errors with their cause. | Google Cloud Logging |
| API | Traces of requests and database queries, through OpenTelemetry | Google Cloud Trace |
| API | Request count, errors and duration; changes applied, repeated and rejected; push failures; backup result and age | Google Cloud Monitoring |
| App | Diagnostic events: change made, sent, rejected or received; copy replaced, when the phone downloaded everything; sync failed, with the number and age of the unsent changes, and restored; reminder scheduled, shown, confirmed, snoozed or missed; notification permission; app version and Android version | The app's own log, then our API, then Cloud Logging |
| App | Crashes and freezes | Firebase Crashlytics |

- Every change keeps its ID from the phone to the database, so one change can be followed from end to end. The log of the phone where it was made also has the ID of the routine or completion, which is what the other phone logs when it arrives.
- The phone tries to sync every few seconds, so it logs the first failure and not the ones after it, until the reason changes.
- Diagnostic events are saved on the phone and sent when there is a connection. They never delay or block a person's changes. The phone keeps at most 7 days or 5 MB, whichever comes first.
- The server keeps logs for 30 days.

## What we never collect

- Names, emails, photos, routine names, shopping items, plant or pet details, notes or any other text a person typed.
- Invite codes, login tokens, push tokens or request bodies.
- Location, advertising IDs, or which screens a person visits. There is no usage analytics.

Records are referred to by ID only. Log calls accept known fields, not whole objects. The simulation fills the app with recognisable text and fails if any of it appears in a log, a trace or a diagnostic event.

## Monitoring

Everything is read in one place, the project's Google Cloud console, from a computer or its phone app. Crashes are in the Firebase console, and the dashboard links to them. There is no monitoring screen inside the app.

**One dashboard**, defined in a file in this repository so that it is reviewed and restored like code. From top to bottom it answers:

1. **Is it working now?** API up or down, errors, response time, database size, age of the last backup.
2. **Are the phones in sync?** For each device: last contact, app version, number and age of unsent changes, last sync failure.
3. **Did the reminders ring?** For each device and day: scheduled, shown, confirmed, snoozed, missed, and whether the phone allows reminders.
4. **Are events moving?** Waiting, retried and set aside, and pushes sent or failed.

**Saved searches**, also in the repository:

- everything about one change, from the tap on one phone to the update on the other;
- everything from one device on one day;
- all reminders that were scheduled and never shown;
- rejected changes and why.

Devices appear by ID and phone model, never by the person's name. A phone that is offline reports later, so its latest data can be missing. The dashboard shows the time of the last contact so that silence is not read as "all good".

### Alerts

An email goes to the maintainer when:

- the API is unreachable or keeps returning errors;
- no backup has finished in the last 26 hours;
- push delivery keeps failing, or an event was set aside;
- a phone reported reminders that were scheduled and not shown;
- a phone has not made contact for 3 days.

Keep the list this short: an alert that is usually ignored gets fixed or removed. Google announced a small monthly charge for each alert condition, so check the current price when setting them up.

### Checking that monitoring works

Monitoring is tested like any other feature. Before the app holds real data, each alert is triggered on purpose once, and one change is followed from end to end with the saved search.

## In development

The simulation writes the same logs to local files, with no Google account needed, and ends with a summary that follows the dashboard: sync, reminders, pushes and errors for each simulated phone. The production build does not write debug logs.

Check the free limits of each Google service before the first deployment.
