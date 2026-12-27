# A desktop build of the app, used only for simulation

Claude has to check its own changes in a running app, but cloud sessions have no hardware support for an Android emulator. Compose Multiplatform also runs on the desktop JVM, so we keep a desktop build of the app and run two copies of it, without a monitor, against the real API and a real PostgreSQL database.

It uses the same screens, local database and sync as the Android app. It is a development tool and is never distributed.

## Consequences

- Shared code cannot depend on Android. Reminders, push, login and the camera sit behind interfaces, which iOS needs anyway.
- A passing simulation does not prove that Android behaves the same. An emulator on GitHub Actions and a manual check on real phones cover that difference.
- The app and the API never read the device clock directly, so the simulation can control the time.
