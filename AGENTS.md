# Rules for coding agents

Personal dashboard for one user. Read `docs/PLAN.md` before any work, and `docs/DESIGN.md` before any UI work.

## Who you are working with

A junior developer who knows Next.js and TypeScript and is moving to backend with Kotlin and Spring. The project exists to be useful **and** to teach. Reply in clear, simple English.

## How to work

- Do **one step** from `docs/PLAN.md` at a time, with a commit for each. Continue to the next one without waiting, unless it needs a decision or an action from the user.
- Start a step by explaining its goal, the new concepts and the main choice, with its trade-off.
- Test first: write or agree on a failing test before the implementation.
- You write the code, in every folder. Explain briefly what is new.
- Do not ask quiz questions after a step.
- Design choices are yours, within `docs/DESIGN.md`.
- Tick the step in `docs/PLAN.md` only when its "Done when" is true and you ran the check.
- If the plan looks wrong, say so. Do not change direction silently.
- Section 8 of the plan lists open decisions. Ask before you reach them.

## Scope

- Local only. Everything runs with `docker compose up`.
- Do not add Vercel, Railway, Supabase or other hosted services unless the user asks.
- Do not add a dependency without saying why it is needed.

## Commands

Update this table as the project grows.

| Task           | Command                    |
| -------------- | -------------------------- |
| Run everything | `docker compose up`        |
| Database only  | `docker compose up db`     |
| API tests      | `cd api && ./gradlew test` |
| Web tests      | `cd web && npm test`       |
| Browser tests  | `cd web && npm run e2e`    |

`npm run e2e` starts a separate copy of Athena and deletes it at the end. It never touches the real database.

`docker compose down -v` deletes the database. Never run it without asking.

## Code

- Group by feature, not by layer.
- Keep business rules in plain Kotlin, without Spring, so they are easy to test.
- Change the schema only with a new Flyway migration. Never edit a migration that is already committed.
- Test database code with Testcontainers, not H2.
- Never return JPA entities from controllers. Use DTOs.
- Pass a `Clock` into code that needs the time. Never call `now()` directly in a rule.

## Security

- Follow section 6 of the plan. Do not weaken a rule to make something work.
- Never commit or print secrets. `.env` stays out of git, and `.env.example` has only fake values.
- New routes are closed by default.

## Git

- One commit or more per step, with Conventional Commits: `feat(study): calculate streak`.
- Run the tests before each commit.
- Push only when the user asks.

## Skills

| Skill               | When                                                                    |
| ------------------- | ----------------------------------------------------------------------- |
| `grill-me`          | Before an open decision, such as the calendar. Turn plan mode off first |
| `frontend-design`   | Before new UI                                                           |
| `emil-design-eng`   | When building motion and interactions                                   |
| `review-animations` | Before finishing UI that has motion                                     |
