#!/usr/bin/env bash
# Every check of the API that a pull request needs, except known vulnerabilities, which CI looks for.
# See docs/testing.md.
set -euo pipefail
cd "$(dirname "$0")"
: "${TEST_DATABASE_URL:?set it to a PostgreSQL server where the tests can create a database, see docs/testing.md}"

step() { printf '\n== %s\n' "$1"; }

step "Generated code is up to date"
generated=(internal/adapters/httpapi/contract/contract.gen.go internal/adapters/postgres/queries/*.go)
before=$(sha256sum "${generated[@]}")
go generate ./...
if [ "$before" != "$(sha256sum internal/adapters/httpapi/contract/contract.gen.go internal/adapters/postgres/queries/*.go)" ]; then
  echo "The contract or the SQL changed. The code was generated again: commit it."
  exit 1
fi

step "Dependencies are listed"
go mod tidy -diff

step "Linters"
go run github.com/golangci/golangci-lint/v2/cmd/golangci-lint@v2.16.0 run ./...

step "Tests"
mkdir -p build
go test -race -count=1 -coverpkg=./internal/... -coverprofile=build/coverage.out ./...

step "Coverage"
go run github.com/vladopajic/go-test-coverage/v2@v2.23.1 --config=.testcoverage.yml
