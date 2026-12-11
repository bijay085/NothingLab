# Contributing to Nothing Lab

Nothing Lab welcomes developers, widget designers, Glyph creators, and users who want to help improve the app. All changes are reviewed by the maintainer through pull requests. Submission does not guarantee acceptance.

## How to contribute

- **Bug reports:** Open a [Bug report](https://github.com/bijay085/NothingLab/issues/new/choose) and include your phone model, Nothing OS version, app version, and steps to reproduce the problem.
- **Feature requests:** Open a [Feature request](https://github.com/bijay085/NothingLab/issues/new/choose) explaining what you want and why it would be useful.
- **Widget designs:** Share a reference image, expected behavior, and code if available.
- **Glyph animations:** Submit original, compatible JSON animations with your preferred credit details.
- **Device testing:** Share your results, especially on Phone (3), which has not yet been tested on a real device.

Report security vulnerabilities privately as described in [SECURITY.md](SECURITY.md).

## Contributing Glyph animations

Previously removed Glyph animations and affected trigger features are permanently removed. Do not submit them again. New, original animations will be added gradually by the maintainer and community creators.

Submit only animations you created yourself or have the original creator's written permission to include and distribute. Include that permission and the creator's credit in your submission when applicable. Do not copy, mirror, or redistribute another website's catalog without authorization.

| Device | JSON version | Values per frame | Asset folder |
|---|---|---|---|
| Phone (4a) Pro | `"v": 4` | 137 | `app/src/main/assets/glyph/` |
| Phone (3) | `"v": 1` | 489 | `app/src/main/assets/glyph_phone3/` |

Never mix the two formats or scale animations from one device to the other. See the [Glyph JSON format](README.md#import-custom-glyph-animations) in the README for file requirements.

You can share your animation through an issue or submit a pull request if you want to integrate it yourself. A code contribution is not required to submit a design.

## Contributor credits

Include the name or username you want credited and any website, social profile, or project links you want associated with your contribution.

Accepted contributions will be credited on GitHub. A dedicated **Credits** section is planned for the app. Credits will be centralized rather than displayed on every individual Glyph animation to keep the interface clean. Original authorship metadata must be retained.

## Glyph website integrations

If you operate an established Glyph creation or sharing website, you can propose a direct integration with Nothing Lab. Users may also suggest websites for consideration.

An integration must meet these requirements:

- Agreement with the website owner and permission to access and use the content.
- Official, documented, stable HTTPS endpoints or direct links for retrieving compatible Glyph files.
- Safe file validation and device compatibility checks before importing content.
- A straightforward browsing and import experience without complicated setup or unnecessary steps for users.
- Nothing Lab must be featured on the partner website as an app supporting its Glyph content.

Integrations that cannot meet these requirements will not be accepted. Proposals can be submitted through an [issue](https://github.com/bijay085/NothingLab/issues/new/choose) or by email at [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com).

## Submitting a pull request

1. Fork the repository and create a branch from `master`.
2. Keep each pull request focused on one feature or fix. Follow the existing code style and project structure.
3. Read [PERFORMANCE_GUIDE.md](PERFORMANCE_GUIDE.md) before adding or modifying widgets or Glyph animations.
4. Run the unit tests: `./gradlew.bat :app:testDebugUnitTest`.
5. For changes affecting Glyph output, widgets, or wallpapers, test on a compatible Nothing phone. Clearly state which devices and features were tested and what remains untested.
6. Open a pull request against `master` and describe what changed, why, and any relevant testing results. Include screenshots for visual changes where useful and credit details for contributed designs.
7. Do not change `versionCode` or `versionName`. The maintainer handles releases.

## What will not be accepted

- Previously removed Glyph content or trigger features.
- Designs submitted without the necessary permission or attribution.
- Binary files (`.jar`, `.aar`, `.so`, `.apk`, `.dex`) without prior discussion.
- The Nothing Glyph Matrix SDK or other vendor binaries.
- Changes to `gradle/wrapper/`, new Gradle repositories, or new dependencies without a clear reason.
- New permissions, network calls, analytics, or tracking without prior discussion.
- Obfuscated, minified, or generated code.

## License

By contributing, you agree to license your contribution under the project's [MIT License](LICENSE). If you submit work created by someone else, you must have written permission to distribute it under these terms and provide the required attribution.
