# Contributing

Thanks for your interest in the Creator Performance Dashboard. This is a personal
portfolio project, but improvements and bug reports are welcome.

## Getting started

1. Fork and clone the repository.
2. Follow the local setup instructions in the [README](README.md).
3. Create a feature branch: `git checkout -b feat/short-description`.

## Development guidelines

- **Backend** (Java 21 / Spring Boot): keep the controller → service → repository
  layering. API endpoints exchange DTOs only — never JPA entities. Validate all
  incoming data with Jakarta Validation annotations and let the
  `GlobalExceptionHandler` shape error responses.
- **Frontend** (React / TypeScript): keep components small and typed. Server
  state lives in TanStack Query; avoid duplicating it in local state.
- **Database**: schema changes go through a new Flyway migration
  (`backend/src/main/resources/db/migration/V<n>__description.sql`). Never edit
  an applied migration.
- **Secrets**: never commit `.env` files, tokens or passwords. Add placeholders
  to the relevant `.env.example` instead.

## Tests

Run both suites before opening a pull request:

```bash
# Backend (requires Docker for Testcontainers)
cd backend && mvn verify

# Frontend
cd frontend && npm test
```

## Commit messages

Use conventional-commit style prefixes: `feat:`, `fix:`, `test:`, `docs:`,
`chore:`, `refactor:`.

## Pull requests

- Keep PRs focused on one change.
- Describe what changed and why, and note any follow-up work.
- Make sure CI is green.
