# Delivery

How a change gets from an idea to the phones. Agreed on 2026-12-27. The checks of the app and of the API run in `.github/workflows/ci.yml`; the rest arrives with its tickets.

## From an idea to the phones

1. **Issue.** The change is described in an issue. If it adds or alters a screen, the screen is drawn in the prototype and approved before any code.
2. **Branch.** The work is done on a branch, with tests, simulation and logs. See [testing](testing.md).
3. **Pull request.** CI runs. The maintainer merges; Claude does not merge its own pull requests. From the first line of code on, nothing is pushed directly to `main`.
4. **API.** Merging a change that affects the API publishes it.
5. **App.** The maintainer decides when to release. A version goes to the maintainer's phone first and to the other phone after it was checked.

An urgent fix follows the same steps. It starts with a test or scenario that fails because of the problem.

## Checks on a pull request

`main` accepts a change only when every required check passes.

| Area | Checks |
|---|---|
| API | golangci-lint, tests against a real PostgreSQL database, govulncheck |
| App | ktlint, detekt, Android Lint, screen tests, Android build |
| Coverage | the limits in [testing](testing.md) |
| Contract | the OpenAPI file is valid, generated code is up to date, and nothing the installed app versions use was removed |
| Database | migrations run on an empty database and on one with the previous schema |
| Text | every string exists in English and Brazilian Portuguese |
| Simulation | the scenarios with two phones; screenshots and logs are kept with the run |
| Security | CodeQL, secret scanning, dependency updates by Dependabot |
| Sonar | duplication, complexity and coverage of new code |

- The Android emulator runs when Android code, reminders, notifications or the local database change, and before each release.
- `cd app && ./gradlew checkAll` runs the same linters, tests, coverage check and simulation locally, so problems are found before pushing.
- The job named `CI` passes only when every other job passed or was not needed. It is the one check that `main` requires.
- `api/check.sh` does the same for the API.
- Changes to documentation alone skip the build and the simulation.
- Sonar starts as information only. It becomes a required check once its rules are adjusted and false alarms are rare.
- A rule is turned off only in the shared configuration or next to the code, with the reason.

## Publishing the API

- The version that passed the checks is the one published; it is not built again.
- Database migrations run first. A migration that reached `main` is never edited, which CI checks, so an empty database and one with the previous schema go through the same steps. They only add; removing a column or table waits until no running API or installed app needs it.
- The new version is started without receiving requests, checked, and only then receives them. If the check fails, the previous version stays in use.
- Going back means sending requests to the previous version. The database is not rolled back.
- GitHub reaches Google Cloud with short-lived credentials, valid only for `main`. No Google key is stored in GitHub.

## Releasing the app

- The API keeps accepting the versions still installed, because phones do not update together.
- Every version is signed with the same key, or Android refuses the update. The key is kept in GitHub's secrets, and the maintainer keeps a copy elsewhere.
- Android does not install an older version over a newer one. To undo a release, publish the earlier code as a new version.
- The real-phone checklist in [testing](testing.md) is done before the second phone receives a version.

## Public repository

The code is public so that branch protection, CodeQL, secret scanning, Sonar and GitHub Actions are free. Anyone can read the code, history, issues, pull requests, and the logs and files of CI runs.

- Never put real data in any of them: names, emails, photos, home content, database copies, production logs or screenshots from a real phone. Examples use invented names.
- Keys, passwords and the signing key live in GitHub's or Google's secret storage. Addresses and account identifiers come from configuration, not from the code.
- Code from a fork never receives secrets and never runs on a trigger that has them.
- The API is reachable from the internet and registration is open, so it limits attempts per address and per account, and the size of requests.
