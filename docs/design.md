# Design

The approved direction is an illustrated window with the home's pets and plants. The full prototype, including sign-in, invites, settings, editing, empty states and error states, was approved on 2026-12-27, so frontend work can start from it. It is on a canvas, in Brazilian Portuguese: https://claude.ai/artifact/BKvFDZPFQPsttnE66RQZUk

## Typography

- Headings: Gabarito
- Body: Figtree

## Colours

| Role | Value |
|---|---|
| Text | `#12302F` |
| Secondary text | `#526C6B` |
| Primary (headers, main buttons) | `#0D4A4C` |
| Window frame | `#083738` |
| Accent button | `#FFE2B4` |
| Window sill and shelves | `#F6C98B` |
| Neutral chip | `#E3ECEA` |
| Outline of fields and empty controls | `#7C9694` |
| Completed task | `#2B7A4B` |
| Error text | `#B3361E` |

## Categories

Category is always shown by icon shape as well as colour.

| Category | Icon | Background | Icon colour |
|---|---|---|---|
| Home | House | `#DCE9F2` | `#2F6C8F` |
| Plants | Drop | `#DDF0E3` | `#2B7A4B` |
| Pets | Paw | `#FFE6CC` | `#A84E12` |
| Personal | Person | `#EFE3F3` | `#7A3F8C` |
| Bills | Receipt | `#FFF0C2` | `#7D5A00` |

## Navigation

Five tabs, in this order:

| Tab | Portuguese label | Content |
|---|---|---|
| Today | Hoje | What to do now |
| Routines | Rotinas | Routines as a list or a calendar |
| Shopping | Compras | The shared shopping list |
| Us | Nós | Letters, and films, series and books |
| Home | Casa | An illustrated shelf that leads to plants, pets and finances |

The first version ships four tabs. Us appears when letters or films and books are built, and finances join the Home shelf later.

The calendar is a view inside Routines, not a tab. Settings open from a button at the top of Home. Sign-in and invite screens have no tab bar.

## Interaction

- Touch targets are at least 44 units on each side.
- The completion control sits on the right of a task row; the category icon sits on the left.
- Deleting or archiving takes effect at once and offers an undo in a short message above the tab bar.
- A photo appears beside the name in a plant's or pet's profile. The illustration stays: a pet's drawing follows its species and coat colour, and a species without a drawing appears as a paw.
- With only one person in the home, the app does not ask who does a routine.
- Losing the connection never blocks an action. The app shows a short notice and sends the changes later.
- Plants look healthy or wilted according to their watering status.
