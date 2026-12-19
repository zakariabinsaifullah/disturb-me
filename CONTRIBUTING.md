# Contributing to Disturb Me

## Workflow

1. Pick a task from [`execution.md`](./execution.md) and mark it `[~]` with your name and the date.
2. Branch from `main`: `feat/p4-3-offline-prayer-times`, `fix/p6-12-cover-flicker`.
3. Commit with the task ID in the subject, using [Conventional Commits](https://www.conventionalcommits.org):

   ```
   feat(prayer): offline prayer time calculation [P4.3]
   fix(monitor): stop cover flicker on fast app switch [P6.12]
   chore(build): bump Compose BOM
   ```

   Types: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `build`, `ci`, `style`, `perf`.
4. Open a PR. The template holds the Definition of Done checklist; CI must be green.
5. When merged, tick the task `[x]` in `execution.md` and update the progress table.

## Before you push

```bash
./gradlew spotlessApply                     # format
./gradlew detekt lintDebug testDebugUnitTest
./gradlew :app:verifyRoborazziDebug         # screenshots match
```

If you changed UI on purpose, re-record the screenshots and commit the new images:

```bash
./gradlew :app:recordRoborazziDebug
```

## Code rules

- **Strings**: every user-visible string lives in `res/values/strings.xml` **and** `res/values-bn/strings.xml`.
  Lint fails the build on hard-coded text or a missing translation. Build sentences per language with
  placeholders (`%1$d`) and `plurals`, never by joining words.
- **Module boundaries**: `feature:*` modules never depend on each other; they share code through `core:*`.
  Background logic lives in `engine:*`. See the architecture section of `execution.md`.
- **Time**: running timers use elapsed time (`SystemClock.elapsedRealtime`), never the wall clock, so changing
  the phone's clock cannot end a cover screen.
- **Dispatchers**: inject them with `@Dispatcher(DmDispatcher.IO)`; don't call `Dispatchers.IO` directly.
- **Privacy**: no usage data leaves the phone. Don't add a network dependency without discussing it first.
- **Comments** explain *why*, not what.
