# Bank connection and expense privacy

Status: planned for after the manual finances area is in use. Nothing here belongs to the first version.

## Goal

Import each person's bank transactions automatically, classify them, and let each person decide what becomes a shared home expense.

## Privacy rules

- Every imported transaction starts as **private**. Only the account's owner can see it.
- The owner chooses what to do with each one: share it as a home expense, keep it private, or ignore it (for example, a transfer between their own accounts).
- Sharing copies only the amount, date, description, category and split. Account details, balances and the original bank record are never shared.
- The other person never sees that private transactions exist: no counts, totals or placeholders.
- Undoing a share removes the expense from the shared area and from the settlement.
- The API enforces these rules, not only the screens. Private transactions never enter the shared sync, and tests cover one person asking for the other's data.
- Bank data never appears in logs, and lock screen notifications never show amounts or merchants.
- Access is read-only. The app never starts payments and never asks for a bank password.
- Disconnecting a bank stops the import and deletes its private transactions. Expenses already shared stay.

### Accepted limitation

Privacy here means privacy inside the app. Whoever runs the server can technically read its database, including private transactions. This was accepted on 2026-12-27 and will not be addressed for now, so the app must not claim otherwise.

## Classification

- Each transaction gets a suggested category and a suggested decision: share, with a split, or keep private.
- Suggestions come first from rules the person created by correcting earlier ones ("always share this supermarket, half and half"), then from the provider's category.
- Rules belong to one person and are private too.
- A suggestion never shares anything by itself. Automatic sharing exists only for a rule the person explicitly turned on.
- An imported payment is matched by amount and date with bills and expenses already in the app. The person confirms the match, so nothing is counted twice.

## Provider options

Findings from 2026-12-27, based on web search results and a community guide. The official pages could not be opened at the time, so check the current terms before building.

- **Pluggy Passport** (formerly Meu Pluggy): a free Open Finance plan for personal use, with an API, up to 5 active connections and a daily refresh.
  - It covers one CPF per account. Each person would need their own account, authorisation and API credentials. Confirm that a two-person home app fits the personal-use terms.
  - Authorisation is reported to last one year.
  - A community guide says transactions arrive with a category; an older official page ties that field to a paid tier.
- **Statement file import (OFX or CSV):** no provider and no stored bank access. A useful first step or fallback, with the same privacy and classification rules.

Sources: [personal use guide](https://docs.pluggy.ai/pt/docs/guides/meu-pluggy-personal-use), [Pluggy FAQ](https://docs.pluggy.ai/pt/docs/get-started/faq), [community guide](https://github.com/fellipefbarros/open-finance-pessoal).

## What the manual version must leave room for

- An expense records its source (manual or imported) and an optional external ID, so imports can be repeated without duplicates.
- Private data is a separate concept from shared data in the model, not a flag added later to shared records.
- The provider sits behind an interface in the API, so it can be replaced.

## Open questions

- How long are private transactions kept?
- Is importing files enough, or is the automatic connection worth its upkeep?
