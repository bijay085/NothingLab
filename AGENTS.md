# Project workflow rules

- Do not automatically build, compile, run, lint, or test after changes. Only do so when explicitly requested.
- Do not push, commit, or otherwise publish to GitHub unless explicitly requested.
- Do not bump versionCode or versionName unless explicitly requested.
- Keep changes scoped to the user's request and do not repeat actions the user has declined.
- Fast update mode: for ordinary update requests, inspect only the affected files, batch the required edits in one pass, avoid repeated full-project scans, and do not add progress narration or run verification unless it is necessary or explicitly requested.
- Release workflow: when the configured GitHub Actions release workflow is present, a push to `master` releases only when `app/build.gradle.kts` contains a version bump. It creates the matching tag, GitHub Release, and signed APK automatically.
- For a release, update both `versionCode`/`versionName` and the matching `VERSION.md` entry before pushing. Code-only pushes without a version bump must not release.

## Releases and VERSION.md

- Releasing is automatic: pushing a commit to `master` that changes `versionName` in `app/build.gradle.kts` makes `.github/workflows/auto-release.yml` create the matching tag and GitHub Release on its own, which then builds and attaches the signed APK. Do not manually create tags or GitHub Releases, and do not re-run the release workflow for a version that already has a tag.
- A release is final: once a version is tagged and released, never edit its entry in VERSION.md, never reuse its version number, and never replace its APK. New work always goes into the next version.
- In `VERSION.md`'s `### Template for a new version` section, the example must always use `X.Y.Z` as the placeholder version, never a real version number. Automation extracts release notes by matching a `## [version] - date` heading; a real version number anywhere in that example, even inside a code block, gets mistaken for a real entry and breaks the release notes. This has already caused a bug once â do not reintroduce it.

## Secrets and the signing keystore

- Never print, log, or commit the contents or values of the `NOTHINGLAB_KEYSTORE_BASE64`, `NOTHINGLAB_KEYSTORE_PASSWORD`, `NOTHINGLAB_KEY_ALIAS`, or `NOTHINGLAB_KEY_PASSWORD` secrets, or the raw keystore file. If a signing secret needs to change, generate or update it and store it as a GitHub Actions secret directly; don't paste secret values into chat, commits, issues, or any file in the repo.
- Never commit `app/libs/glyph-matrix-sdk-2.0.aar` or any other copy of the Glyph Matrix SDK to the repo. Its license does not allow redistribution; the build downloads and checksum-verifies it automatically instead (see `app/build.gradle.kts`).

## Before changing VERSION.md or the release workflows

- Before committing a change to `VERSION.md` or `.github/workflows/auto-release.yml`, simulate the release-notes extraction regex against the current file content and confirm it matches exactly one real entry for the version being released. Don't assume a prose or table example is safe just because it isn't a `##` heading — check.
- A version bump (`versionName`/`versionCode` in `app/build.gradle.kts`) and its matching `VERSION.md` entry must land in the same commit, or the entry must already exist on master before the version-bump commit is pushed. The auto-release workflow fires the moment `versionName` changes; if VERSION.md has no matching `## [version] - date` entry yet, the release notes fall back to a bare "Release <version>" with no changelog.
