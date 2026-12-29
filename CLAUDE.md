# Home App

## Language

Everything in this repository is written in English: the project name and description, file names, code, identifiers, comments, tests, documentation, ADRs, commit messages, branches, issues and pull requests.

User-facing text, including notifications, is never hardcoded. It lives in string resources, with resource keys in English. The app ships in two languages: English is the default, and Brazilian Portuguese (`pt-BR`) is the translation the users see. Every new string is added in both languages in the same change.

## Writing user-facing text

This rule applies to every string the user can read: screens, buttons, errors, empty states, notifications, accessibility labels and sample data, in both languages.

Text must sound like something a person would say in everyday conversation. Text that reads as AI-written is a defect and is fixed before the change is finished.

- Say only what the person needs at that moment. Do not explain how the app works or justify a rule.
- Use the common word for an action: "Adicionar foto", not "Juntar uma foto"; "Agendar carta", not "Guardar até a data".
- Prefer one short, complete sentence. Avoid clipped fragments, dramatic pauses, slogans and poetic phrasing.
- Errors say what to do: "Informe o valor."
- Write the Portuguese text as Portuguese, not as a translation of the English.
- Read each new string aloud in its screen before finishing. If it sounds odd, rewrite it or remove it.

| Avoid | Use |
|---|---|
| Marina ainda não confirmou. Só ela confirma, no celular dela. | Marina ainda não confirmou. |
| Os dois recebem. O aviso some quando um concluir. | O lembrete vai para os dois. |
| Sem internet. Pode continuar: o que você mudar é enviado quando o sinal voltar. | Você está sem internet. As mudanças serão enviadas quando a conexão voltar. |

The prototype linked in `docs/design.md` is the reference for the Portuguese text.

## Checking a change

Never say that a change works without having seen it work. Follow "Every change made by Claude" in `docs/testing.md`: tests, coverage, simulation, screenshots and logs, then a report of what was and was not checked.

Before opening a pull request, run `cd app && ./gradlew checkAll` for the app and `api/check.sh` for the API. Both need `TEST_DATABASE_URL`, see [testing](docs/testing.md). The screenshots of the simulation are in `app/desktop/build/simulation`.

New behaviour that can fail out of sight, such as sync, reminders and background work, gets logs or diagnostic events in the same change. Never log personal content. See `docs/observability.md`.

## Delivering a change

- Follow `docs/delivery.md`. Code goes through a branch and a pull request, and the maintainer merges it.
- This repository is public. Never put real names, emails, photos, home data, production logs, keys or account identifiers in code, commits, issues, pull requests or CI output.

## Context

- Read `docs/initial-decisions.md` for scope, rules and architecture.
- Read `docs/design.md` before building any screen.
- Read `docs/code-structure.md` before adding a file or a folder.

## Agent skills

### Which skill to use

| When | Skill |
|---|---|
| Building a ticket | `implement`, with `tdd` |
| Deciding folders, modules or what a module offers to the others | `codebase-design`, before writing the code |
| A term is new or unclear, or a decision is hard to reverse | `domain-modeling`, updating `GLOSSARY.md` or `docs/adr/` |
| A bug whose cause is not obvious | `diagnosing-bugs` |
| Before asking for the maintainer's review | `code-review`, then `pr` |
| After several tickets, or when changes start to feel scattered | suggest `improve-codebase-architecture` to the maintainer |

### Issue tracker

Issues and specs live in this repo's GitHub Issues, reached through `gh api` REST calls. See `docs/agents/issue-tracker.md`.

### Triage labels

The five default labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human` and `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
