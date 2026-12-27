# Issue tracker: GitHub

Issues and specs for this repo live as GitHub issues in `joaopiraja100-jpg/home-app`.

Use `gh api` with the REST endpoints below. Claude Code cloud sessions block GitHub's GraphQL API, so `gh issue`, `gh label`, `gh pr` and `gh repo view` can fail there with HTTP 403. The REST commands work in cloud sessions and on a local machine.

## Conventions

Run these inside the clone: `gh` fills in `{owner}` and `{repo}` from the git remote. Issue titles and bodies are written in English.

- **Create an issue**: write the body to a temporary file, then `gh api 'repos/{owner}/{repo}/issues' -f title="..." -F body=@body.md -f 'labels[]=ready-for-agent' --jq '{number, id, html_url}'`.
- **Read an issue**: `gh api 'repos/{owner}/{repo}/issues/<n>'` and `gh api --paginate 'repos/{owner}/{repo}/issues/<n>/comments'`.
- **List issues**: `gh api --paginate 'repos/{owner}/{repo}/issues?state=open&labels=<label>' --jq '.[] | select(.pull_request | not) | {number, title, labels: [.labels[].name]}'`. This endpoint also returns pull requests, so keep the `select`.
- **Edit an issue**: `gh api -X PATCH 'repos/{owner}/{repo}/issues/<n>' -f title="..." -F body=@body.md`.
- **Comment**: `gh api 'repos/{owner}/{repo}/issues/<n>/comments' -F body=@comment.md`.
- **Add a label**: `gh api 'repos/{owner}/{repo}/issues/<n>/labels' -f 'labels[]=<label>'`.
- **Remove a label**: `gh api -X DELETE 'repos/{owner}/{repo}/issues/<n>/labels/<label>'`.
- **Close**: post the explanation as a comment, then `gh api -X PATCH 'repos/{owner}/{repo}/issues/<n>' -f state=closed -f state_reason=completed` (or `not_planned`).

### Sub-issues and blocking

These endpoints take the issue's numeric **database id**, not its `#number`. Get it with `gh api 'repos/{owner}/{repo}/issues/<n>' --jq .id`.

- **Make an issue a sub-issue**: `gh api 'repos/{owner}/{repo}/issues/<parent>/sub_issues' -F sub_issue_id=<child-id>`.
- **List sub-issues**: `gh api --paginate 'repos/{owner}/{repo}/issues/<parent>/sub_issues'`.
- **Mark as blocked**: `gh api 'repos/{owner}/{repo}/issues/<child>/dependencies/blocked_by' -F issue_id=<blocker-id>`.
- **Count open blockers**: `gh api 'repos/{owner}/{repo}/issues/<n>' --jq .issue_dependencies_summary.blocked_by`. Zero means the ticket can start.

If either feature is unavailable, put `Part of #<parent>` or `Blocked by: #<n>, #<n>` at the top of the child's body.

File issues only into this repo. Never file into `mattpocock/skills`.

## Pull requests as a triage surface

**PRs as a request surface: no.** _(`/triage` reads this flag.)_

## When a skill says "publish to the issue tracker"

Create a GitHub issue.

## When a skill says "fetch the relevant ticket"

Read the issue and its comments, as above.

## Wayfinding operations

Used by `/wayfinder`. The **map** is a single issue with **child** issues as tickets.

- **Map**: an issue labelled `wayfinder:map`, holding the Notes / Decisions-so-far / Fog body.
- **Child ticket**: a sub-issue of the map, labelled `wayfinder:<type>` (`research`, `prototype`, `grilling` or `task`).
- **Frontier query**: list the map's open sub-issues and drop any with an open blocker or an assignee. The first in map order wins.
- **Claim**: `gh api 'repos/{owner}/{repo}/issues/<n>/assignees' -f 'assignees[]=<login>'`, before any other write.
- **Resolve**: comment with the answer, close the issue, then add a short summary and link to the map's Decisions-so-far.
