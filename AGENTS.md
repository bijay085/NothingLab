# Project workflow rules

- Do not automatically build, compile, run, lint, or test after changes. Only do so when explicitly requested.
- Do not push, commit, or otherwise publish to GitHub unless explicitly requested.
- Do not bump versionCode or versionName unless explicitly requested.
- Keep changes scoped to the user's request and do not repeat actions the user has declined.

## Releases and VERSION.md

- Releasing is automatic: pushing a commit to `master` that changes `versionName` in `app/build.gradle.kts` makes `.github/workflows/auto-release.yml` create the matching tag and GitHub Release on its own, which then builds and attaches the signed APK. Do not manually create tags or GitHub Releases, and do not re-run the release workflow for a version that already has a tag.
- A release is final: once a version is tagged and released, never edit its entry in VERSION.md, never reuse its version number, and never replace its APK. New work always goes into the next version.
- In `VERSION.md`'s `### Template for a new version` section, the example must always use `X.Y.Z` as the placeholder version, never a real version number. Automation extracts release notes by matching a `## [version] - date` heading; a real version number anywhere in that example, even inside a code block, gets mistaken for a real entry and breaks the release notes. This has already caused a bug once — do not reintroduce it.
