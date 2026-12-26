# Home App

## Language

Everything in this repository is written in English: the project name and description, file names, code, identifiers, comments, tests, documentation, ADRs, commit messages, branches, issues and pull requests.

User-facing text, including notifications, is never hardcoded. It lives in string resources, with resource keys in English. The app ships in two languages: English is the default, and Brazilian Portuguese (`pt-BR`) is the translation the users see. Every new string is added in both languages in the same change.

## Context

- Read `docs/initial-decisions.md` for scope, rules and architecture.
- Read `docs/design.md` before building any screen.
