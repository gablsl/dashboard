# Personal dashboard: project plan

Approved on 2026-12-27. Tick a step only when its "Done when" is true.

## 1. Goal

A personal dashboard for one user, built as a real project and as backend practice (Kotlin, Spring, SQL, Docker, auth).

First version pages:

1. **Home:** today at a glance
2. **Calendar:** events for the week
3. **Study:** study blocks, current Full Cycle module, study streak

**For now the project is local only.** `docker compose up` starts everything: database, API and web. There is no Vercel, Railway or Supabase in this version.

Not in the first version: finance, two-factor login, hosting. See section 9.

## 2. Stack

| Part        | Choice                                                   | Why                                                                               |
| ----------- | -------------------------------------------------------- | --------------------------------------------------------------------------------- |
| Web         | Next.js + TypeScript                                     | Already used at work, so study time goes to the backend                           |
| API         | Spring Boot 4 + Kotlin, Java 25 (LTS), Gradle Kotlin DSL | The backend stack to learn                                                        |
| Database    | PostgreSQL in Docker, with a named volume                | Same database engine that Supabase uses, so moving later is simple                |
| Data access | Spring Data JPA                                          | Common in backend jobs                                                            |
| Migrations  | Flyway                                                   | The schema is versioned in git. Hibernate only validates it (`ddl-auto=validate`) |
| API tests   | JUnit 5, Testcontainers, MockMvc                         | Database tests run on real PostgreSQL, not on H2                                  |
| Web tests   | Vitest, Playwright                                       | Unit tests, plus a few browser tests for critical flows                           |

Check the current stable versions when creating each project, then pin them. Many Spring tutorials are still for Boot 3, so prefer the official Boot 4 documentation.

## 3. Structure

```
dashboard/
  api/              Spring Boot + Kotlin, Dockerfile
  web/              Next.js, Dockerfile
  docs/             PLAN.md, DESIGN.md, decisions/
  .github/          CI workflow
  compose.yaml      db + api + web
  .env.example      variable names with fake values
  AGENTS.md         rules for coding agents
  CLAUDE.md         points to AGENTS.md
```

One repository, because one feature often changes both the API and the web.

Inside `api/`, group code by feature (`auth`, `study`, `calendar`), not by layer. Each feature has its own controller, service and repository.

## 4. How it runs

```
browser -> web (localhost:3000) -> api (8080) -> db (5432)
```

- The browser only talks to Next.js, which forwards `/api/*` to Spring. Login cookies then belong to one origin, now and after a future deploy.
- The API address must be read **at runtime**. Rewrites in `next.config` can be fixed at build time, which breaks inside a Docker image. Verify this in step 5.
- Every published port binds to `127.0.0.1`, so other devices on the network cannot reach it.
- Start order uses health checks: the API waits for the database, and the web waits for the API.
- The API container has a 512 MB memory limit. This keeps the JVM light and keeps cheap hosting possible.

Two ways to run it:

| Situation         | Command                                                                             |
| ----------------- | ----------------------------------------------------------------------------------- |
| Use the dashboard | `docker compose up`                                                                 |
| Write code        | `docker compose up db`, then run the API in IntelliJ and the web with `npm run dev` |

## 5. Database schema

| Table           | Main columns                                                        | Rules                                                                            |
| --------------- | ------------------------------------------------------------------- | -------------------------------------------------------------------------------- |
| `app_user`      | id, email, password_hash, timezone                                  | email is unique                                                                  |
| `refresh_token` | id, user_id, token_hash, family_id, expires_at, used_at, revoked_at | token_hash is unique; never store the token itself                               |
| `login_attempt` | id, email, ip, succeeded, attempted_at                              | index on email + attempted_at                                                    |
| `course`        | id, user_id, name                                                   |                                                                                  |
| `course_module` | id, course_id, title, position, status, started_at, finished_at     | only one `IN_PROGRESS` per course (partial unique index)                         |
| `study_block`   | id, user_id, course_id, weekday, start_time, end_time, activity                | end_time is after start_time                                                     |
| `study_session` | id, user_id, block_id, module_id, study_date, minutes, completed_at | block_id + study_date is unique, so a block cannot be completed twice in one day |

- **Streak** is calculated from `study_session`, never stored. A stored number can become wrong.
- **Dates:** store moments in UTC. `study_date` is the local date in the user's time zone (`America/Sao_Paulo`). At 21:30 in Sao Paulo it is already the next day in UTC, so getting this wrong breaks the streak.
- **Calendar tables** wait for the decision in step 26.

## 6. Security

The app is local for now, but auth is built to public standard, so going live does not mean rewriting it.

- **One user.** The sign-up page works only until the first account exists, then it closes. The password is never in a file. Changed on 2026-12-27: before, the account came from `.env`. **Before going live:** create the account first, because the first visitor could take it.
- **Two database users.** Flyway uses the administrator to change tables. The API uses `athena_api`, which can only read and write data.
- **Passwords:** BCrypt, strength 12.
- **Access token:** JWT, 15 minutes, in a cookie with `HttpOnly`, `Secure`, `SameSite=Lax`.
- **Refresh token:** random value, 30 days, stored as a hash, cookie limited to `/api/auth`. It is replaced on each use. If an old one comes back, revoke its whole family.
- **Two tabs refreshing together** can look like token theft. Make the web send only one refresh at a time, and test this case.
- **CSRF protection is on**, because browsers send cookies automatically.
- **CORS** allows one origin, read from an environment variable.
- **Login rate limit:** counted in PostgreSQL, so a restart does not reset it. Slow repeated failures down instead of locking the account, so nobody can lock the owner out.
- **Same error** for wrong email and wrong password.
- **Secrets** live only in `.env`, which is in `.gitignore`. The API refuses to start if the JWT secret is missing or shorter than 32 bytes.

`Secure` cookies work on `http://localhost` in Chrome and Firefox, but may fail in Safari.

## 7. Steps

Each step is about one 50-minute practice block (20:00 to 20:50). These are estimates, and the auth steps may take longer. If a step does not fit, split it.

### Phase 1: Foundations (Docker)

- [x] **1. Repository and database.** Git, `.gitignore`, `.env.example`, PostgreSQL in Compose with a volume. _Done when:_ `docker compose up` shows a healthy database.
- [x] **2. API skeleton.** `GET /api/health`, test first. _Done when:_ the test failed, then passed.
- [x] **3. API Dockerfile.** Multi-stage, non-root user, health check. _Done when:_ it runs healthy under 512 MB.
- [x] **4. Web skeleton.** A page that shows the API status through the `/api/*` proxy. _Done when:_ it shows both "online" and "offline" correctly.
- [x] **5. Full Compose.** Web Dockerfile, start order, ports on `127.0.0.1`. _Done when:_ a fresh clone runs with `.env` and `docker compose up`.
- [x] **6. CI.** GitHub Actions runs all tests. _Done when:_ a broken test makes the check fail.

### Phase 2: Study logic (SOLID, TDD, SQL)

- [x] **7. First migration.** `app_user`, `course` and `course_module`, tested with Testcontainers. _Done when:_ the database rejects two modules in progress in one course.
- [x] **8. Module rules.** Start and finish a module, in plain Kotlin. _Done when:_ unit tests cover valid and invalid changes.
- [x] **9. Study blocks.** Create, list, edit and delete weekly blocks. _Done when:_ a block that ends before it starts is rejected.
- [x] **10. Complete a session.** _Done when:_ completing the same block twice in a day creates one session.
- [x] **10b. Courses and modules in the API.** Save them, start and finish a module, and link a block to a course. _Done when:_ a completed block saves the module in progress of its course.
- [x] **11. Streak.** Pure function, strict TDD. _Done when:_ tests cover no sessions, a missed weekday, weekends, today not done yet, and 23:59 against 00:01 local time.
- [x] **12. Errors.** Validation and one error format (Problem Details). _Done when:_ no response exposes a stack trace.
- [x] **12b. Limited database user.** Flyway changes the tables with one user, and the API reads and writes data with another. _Done when:_ a test shows that the API user cannot create or drop a table, and is not a superuser.

The study endpoints used one fixed development user until step 14.

### Phase 3: Login (auth)

- [x] **13. Owner account.** Sign-up page and BCrypt. _Done when:_ the page creates the account, and a second sign-up is refused, even at the same moment.
- [x] **14. Closed by default.** _Done when:_ every route except health and login returns 401 without a session, and the fixed development user is gone.
- [x] **15. Login.** JWT in a cookie. _Done when:_ tests check the cookie flags, expiry and a changed token.
- [ ] **16. Refresh.** Rotation. _Done when:_ each refresh token works once.
- [ ] **17. Reuse and logout.** _Done when:_ reusing an old token revokes the family, and logout revokes the session.
- [ ] **18. CSRF and CORS.** _Done when:_ a write without a CSRF token fails, and another origin is refused.
- [ ] **19. Rate limit.** _Done when:_ repeated failures return 429, including after an API restart.
- [x] **20. Login page.** _Done when:_ a Playwright test logs in, reloads and logs out.

### Phase 4: Study page

- [ ] **21. Design prototype.** Try the direction in `DESIGN.md` with sample data. _Done when:_ the look is approved and `DESIGN.md` is updated.
- [ ] **22. Study page.** Today's blocks, current module, streak. _Done when:_ it has loading, empty and error states.
- [ ] **23. Complete a block.** _Done when:_ it works by mouse and keyboard, and a failed save is visible.
- [ ] **24. Backup.** One command to dump the database and one to restore it. _Done when:_ a restore was tested on an empty volume.
- [ ] **25. Security check.** Review section 6 line by line, plus dependencies and git history for secrets. _Done when:_ each line has a test or a written check.

### Phase 5: Calendar

- [ ] **26. Decide.** Answer the calendar questions in section 8 and write a decision note. _Done when:_ provider, access and tables are decided.
- [ ] **27. Provider interface.** `CalendarProvider` with a fake version for tests. _Done when:_ the rest of the app does not know which calendar is behind it.
- [ ] **28. Real provider.** _Done when:_ it reads real events, and tests do not need the internet.
- [ ] **29. Save events.** _Done when:_ the page still shows the last saved events if the provider is down.
- [ ] **30. Week page.** _Done when:_ all-day, repeated and overlapping events look right.

### Phase 6: Home

- [ ] **31. Today endpoint.** Joins events, blocks and streak. _Done when:_ a calendar failure does not break the rest.
- [ ] **32. Home page.** The day as a timeline. _Done when:_ it matches `DESIGN.md`.
- [ ] **33. Polish.** Motion, mobile, keyboard and reduced motion. _Done when:_ `review-animations` has no open problems.

## 8. Decisions

### Open: ask before step 26

1. **Which calendar?** Google has a full API and is the suggested start. Proton would probably be a read-only share link. The work Outlook may need company permission.
2. **View only, or also create and edit?** Suggested: view only, because it needs less access and less code.

### Assumed: change them if they are wrong

| Topic      | Assumption                                                                                             | Confirm before |
| ---------- | ------------------------------------------------------------------------------------------------------ | -------------- |
| Streak     | **Confirmed on 2026-12-27:** one completed block keeps the day. A weekend without study does not break it, and weekend study counts. Today does not break it until it ends | Done           |
| Study Room | **Confirmed on 2026-12-27:** the dashboard is the main study record. No connection with the game for now | Done           |

## 9. Later

- **Finance page.** Current data is in Notion.
- **Two-factor login.** Do it before or together with going live.
- **Going live** with Vercel (web), Railway (API) and Supabase (database only). Findings from 2026-12-27, to check again then:
  - Free Railway services sleep after 5 to 10 minutes without outbound traffic. The first request can be slow or return a 502, so the web needs a "waking up" state.
  - Open database connections keep a Railway service awake and use credit. Let the connection pool shrink to zero.
  - Railway's pages disagreed on the free monthly credit ($1 or $5).
  - A Supabase community thread says Railway has no outbound IPv6, so use Supabase's session pooler.
  - Free Supabase projects pause after a week of low activity.
  - Turn off Supabase's Data API.
  - Add a secret header between Next.js and Spring, so nobody can skip the web and call the API directly.
