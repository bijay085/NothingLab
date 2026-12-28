# Contributing to Nothing Lab

Thanks for helping improve Nothing Lab. Developers, widget designers, Glyph creators and everyday users are all welcome.

Nothing Lab is a one-person project maintained in spare time. Every contribution is reviewed, but not every one can be accepted, and replies may take some time.

## Ways to help

| What you want to do | How |
|---|---|
| Report a bug | Open a [bug report](https://github.com/bijay085/NothingLab/issues/new/choose) with your phone model, Nothing OS version, app version and the steps that cause the problem. |
| Suggest a feature | Open a [feature request](https://github.com/bijay085/NothingLab/issues/new/choose) and explain what you want and why it helps. |
| Test on your phone | Share which widgets, wallpapers or Glyph features work or fail on your model. See [Device testing](#device-testing). |
| Share a widget idea | Send a reference image and how it should behave, plus code if you have it. |
| Share a Glyph animation | Send an original JSON animation with the credit details you want. See [Glyph animations](#glyph-animations). |
| Change the code | Open a pull request. See [Pull requests](#pull-requests). |
| Report a security problem | See [SECURITY.md](SECURITY.md). |

You do not need to write code to contribute. Testing, bug reports and designs help just as much.

## Device testing

Test results from any Nothing phone other than Phone (4a) Pro are very welcome, especially Phone (3), the other phone with a Glyph Matrix. The current status is in the README under [Compatibility](README.md#compatibility).

In your report, include:

- Your phone model and Nothing OS version
- Which widgets, wallpapers or Glyph features work, and which fail
- Screenshots or a screen recording of any problem

## Glyph animations

Rules for every animation:

- Submit only animations you made yourself, or ones whose creator gave you written permission to share. Include that permission and the creator's credit.
- Do not copy or mirror another website's Glyph catalog without permission.
- Make a separate file for each phone. Never mix the two formats or scale an animation from one phone to the other.

- Use the file format in the README under [Import custom Glyph animations](README.md#import-custom-glyph-animations). Phone (4a) Pro files go in `app/src/main/assets/glyph/` and Phone (3) files in `app/src/main/assets/glyph_phone3/`.

Share your animation in an issue, or open a pull request if you want to add it yourself.

## Credits

Tell us the name or username you want credited, plus any website, social profile or project links.

Accepted contributions are credited on GitHub and, where needed, in the README. A larger contribution will also be credited in the app once the in-app **Credits** section is available. Credits are kept in one place instead of on every Glyph animation, to keep the app clean. Original authorship details in a file must stay in place.

## Glyph website integrations

If you run an established website for creating or sharing Glyph animations, you can propose a direct integration with Nothing Lab. Anyone can also suggest a website.

An integration needs:

- An agreement with the website owner and permission to use the content.
- Official, documented and stable HTTPS links or endpoints for compatible Glyph files.
- Safe file checks and phone compatibility checks before anything is imported.
- Simple browsing and importing, with no complicated setup for users.
- Nothing Lab listed on the partner website as an app that supports its Glyphs.

Integration partners are credited on GitHub and in the README now, and in the in-app **Credits** section once it is added. Integrations that cannot meet these requirements will not be accepted.

Send proposals through an [issue](https://github.com/bijay085/NothingLab/issues/new/choose) or by email at [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com).

## Pull requests

1. Fork the repository and create a branch from `master`. See [Build from source](README.md#build-from-source) to set up the project.
2. Keep each pull request to one feature or fix, and follow the existing code style and folder structure.
3. Build the debug APK as shown in [Build from source](README.md#build-from-source).
4. If your change affects Glyphs, widgets or wallpapers, test it on a compatible Nothing phone. Say which phones and features you tested, and what is still untested.
5. Open the pull request against `master`. Describe what changed and why, add screenshots for visual changes, and include credit details for any designs.
6. Do not change `versionCode` or `versionName`. The maintainer handles releases.

## What will not be accepted

- Glyph content or trigger features that were removed (see the README's [Important update](README.md#important-update)).
- Designs without the needed permission or credit.
- Binary files (`.jar`, `.aar`, `.so`, `.apk`, `.dex`) without discussing them first.
- The Nothing Glyph Matrix SDK or other vendor files.
- Changes to `gradle/wrapper/`, new Gradle repositories or new dependencies without a clear reason.
- New permissions, network calls, analytics or tracking without discussing them first.
- Obfuscated or minified code, or generated code other than Glyph JSON files made by the scripts in `tools/glyph_generator/`.

## License

By contributing, you agree that your contribution is shared under the project's [Nothing Lab License 1.0](LICENSE). If you submit work made by someone else, you must have their written permission to share it under these terms, and you must include their credit.
