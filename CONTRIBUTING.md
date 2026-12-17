# Contributing

We work on separate branches and merge to `main` through pull requests. `main` should always build and pass CI.

## Branches

Create one branch per change, from an up-to-date `main`:

```bash
git switch main
git pull
git switch -c <type>/<short-description>
```

Branch prefixes follow the Conventional Commits type:

- `feat/...` — new functionality (e.g. `feat/ble-auto-save`)
- `fix/...` — bug fix (e.g. `fix/csv-import-quoting`)
- `docs/...` — documentation (e.g. `docs/install-notes`)
- `chore/...` — maintenance and tooling (e.g. `chore/branch-workflow`)
- `refactor/...` — code restructuring without behavior change
- `test/...` — tests only
- `ci/...` — CI configuration

## Conventional Commits

Commit messages and pull request titles use Conventional Commits:

```text
<type>(<optional scope>): <short imperative description>
```

Examples:

- `feat(ble): auto-save stable readings`
- `fix(csv): handle quoted commas on import`
- `docs: translate README to English`
- `chore(ci): add Android build workflow`
- `refactor(db): extract measurement mapper`

Common types: `feat`, `fix`, `docs`, `chore`, `refactor`, `test`, `ci`, `build`, `perf`, `style`.

## Pull request flow

1. Push your branch and open a PR targeting `main`.
2. Use a Conventional Commits-style PR title.
3. Make sure CI passes: lint, unit tests, debug APK build.
4. Merge with squash so `main` gets one clean Conventional Commit per PR.
5. Keep the working branch (local and remote) after merge. Delete a branch only when explicitly asked — never on your own initiative.

Before opening a PR, run locally:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
./gradlew lintDebug testDebugUnitTest assembleDebug
```

## Local-only files

`.agents/` is local agent context and is git-ignored. Do not commit it.
