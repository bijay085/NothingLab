# Security Policy

## Supported versions

Only the latest release of Nothing Lab gets security fixes. Versions from before the December 2026 reset are not supported; see the README's [Important update](README.md#important-update) to upgrade.

## Safe downloads

- Download Nothing Lab only from the official [Releases page](https://github.com/bijay085/NothingLab/releases).
- Each release includes the APK and a matching `.sha256` file. Before installing, check that the APK's SHA-256 checksum matches the one in that file. If they do not match, do not install it.
- Each release APK has a GitHub build provenance attestation from the repository's GitHub Actions workflow. Verify it with `gh attestation verify NothingLab-vX.Y.apk --repo bijay085/NothingLab`.
- Do not install modified APKs or copies from other websites, and only import Glyph files from people you trust.

To get the APK's checksum, run one of these in the folder where you saved it:

```text
Windows (PowerShell):  Get-FileHash NothingLab-vX.Y.apk -Algorithm SHA256
macOS:                 shasum -a 256 NothingLab-vX.Y.apk
Linux:                 sha256sum NothingLab-vX.Y.apk
```

## Reporting a vulnerability

Please report security problems privately. Do not post them in public issues, discussions or pull requests.

1. Open the [Security tab](https://github.com/bijay085/NothingLab/security/advisories/new) and select **Report a vulnerability**.
2. If that does not work for you, email [bijaykoirala003@gmail.com](mailto:bijaykoirala003@gmail.com).

Include:

- Your app version, phone model and Nothing OS version.
- What the problem is and what harm it could cause.
- Steps to reproduce it.
- Logs or screenshots, with personal or sensitive information removed.

Use the same private channel for security problems with Glyph imports or third-party integrations. Never include passwords, signing keys, access tokens or other secrets in your report.
