#!/usr/bin/env bash
# Compares the contract and the migrations with another commit: api/check-compatibility.sh origin/main
set -euo pipefail
base=$(git rev-parse --verify "$1^{commit}")
cd "$(dirname "$0")"

edited=$(git diff --name-only --no-renames --diff-filter=DMT "$base" HEAD -- internal/adapters/postgres/migrations)
if [ -n "$edited" ]; then
  echo "A migration that was already used cannot change. Add a new one instead of editing:"
  echo "$edited"
  exit 1
fi

if ! git cat-file -e "$base:contract/openapi.yaml" 2>/dev/null; then
  echo "That commit has no contract to compare with."
  exit 0
fi
mkdir -p build
git show "$base:contract/openapi.yaml" > build/previous-openapi.yaml
go run github.com/oasdiff/oasdiff@v1.46.0 breaking build/previous-openapi.yaml ../contract/openapi.yaml --fail-on ERR
