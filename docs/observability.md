# Logs and telemetry

Agreed on 2026-12-27. Part of the first version, because problems with sync and reminders happen on a phone, often offline, and leave no other trace.

It must answer three questions: did the reminder ring, did the change reach the other phone, and what failed?

## What we collect

| Source | What | Where it goes |
|---|---|---|
| API | One structured log line per request: route, status, duration, device ID, home ID and trace ID. Errors with their cause. | Google Cloud Logging |
| API | Traces of requests and database queries, through OpenTelemetry | Google Cloud Trace |
| API | Request count, errors and duration; operations applied, repeated and rejected; push failures; backup result and age | Google Cloud Monitoring |
| App | Diagnostic events: sync started, finished or failed; number and age of unsent changes; reminder scheduled, shown, confirmed, snoozed or missed; notification permission; app version and Android version | The app's own log, then our API, then Cloud Logging |
| App | Crashes and freezes | Firebase Crashlytics |

- Every operation keeps its ID from the phone to the database, so one change can be followed from end to end.
- Diagnostic events are saved on the phone and sent when there is a connection. They never delay or block a person's changes. The phone keeps at most 7 days or 5 MB, whichever comes first.
- The server keeps logs for 30 days.

## What we never collect

- Names, emails, photos, routine names, shopping items, plant or pet details, notes or any other text a person typed.
- Invite codes, login tokens, push tokens or request bodies.
- Location, advertising IDs, or which screens a person visits. There is no usage analytics.

Records are referred to by ID only. Log calls accept known fields, not whole objects. The simulation fills the app with recognisable text and fails if any of it appears in a log, a trace or a diagnostic event.

## Alerts

An email goes to the maintainer when:

- the API is unreachable or keeps returning errors;
- no backup has finished in the last 26 hours;
- push delivery keeps failing.

## In development

The simulation writes the same logs to local files, with no Google account needed. The production build does not write debug logs.

Check the free limits of each Google service before the first deployment.
