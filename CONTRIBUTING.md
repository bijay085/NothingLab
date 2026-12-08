# Contributing to Nothing Lab

Thanks for helping. All changes go through pull requests and are reviewed by the maintainer before merging. Not every pull request will be merged.

## Reporting bugs and ideas

Open an issue using the Bug report or Feature request template. For bugs, include your phone model and Nothing OS version.

Do not report security problems in public issues. See [SECURITY.md](SECURITY.md).

## Making a change

1. Fork the repository and create a branch from `master`.
2. Keep one feature or fix per pull request.
3. Follow the existing code style and project structure.
4. Run the unit tests: `./gradlew.bat :app:testDebugUnitTest`
5. If your change affects Glyph output, widgets or wallpapers, test it on a compatible Nothing phone and say what you tested in the pull request.
6. Open a pull request against `master` and describe what changed and why.

## What will not be accepted

- Binary files (`.jar`, `.aar`, `.so`, `.apk`, `.dex`) unless discussed first in an issue.
- Changes to `gradle/wrapper/`, new Gradle repositories or new dependencies without a clear reason.
- New permissions, network calls, analytics or tracking without prior discussion.
- Obfuscated, minified or generated code.
- The Nothing Glyph Matrix SDK or any other vendor binary.

## License

By contributing, you agree that your contribution is licensed under the MIT License of this project.
