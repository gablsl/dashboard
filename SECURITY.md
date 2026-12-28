# Security

Athena is a personal, local-only dashboard with one user. The security rules live in [section 6 of the plan](docs/PLAN.md#6-security). This file explains what we protect and what to do when something goes wrong.

## What we protect

| What                               | Main risk                               | Protection                                                    |
| ---------------------------------- | --------------------------------------- | ------------------------------------------------------------- |
| Secrets in `.env`                  | Committed to git by mistake             | `.gitignore`, and only fake values in `.env.example`          |
| Database                           | Reached by another device on the network | Port open only on `127.0.0.1`, password required              |
| Study and calendar data in backups | Copied or committed                     | Dumps are ignored by git                                      |
| Login and session (from phase 3)   | Stolen password or token                | Section 6 of the plan                                         |

Not covered: someone who already controls this computer.

## Before each commit

- Read `git diff --staged` and look for passwords, tokens and real personal data.
- Check that new ports use `127.0.0.1`.
- Every new route is closed by default. If one must be open, add it to `SecurityConfiguration` and `ClosedByDefaultTest`.

## If a secret leaks

1. Replace the secret first. Deleting the commit is not enough, because copies may exist.
2. For the database, change the password inside PostgreSQL too. Editing `.env` alone does not change an existing database.
3. Then clean the git history.
