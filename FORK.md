# Fork notice

This repository is an unofficial fork of [Cryptomator for Android](https://github.com/cryptomator/android) for personal sideloading. It is not published by Skymatic and it is not the official Cryptomator app.

- Upstream commit: `7fbec3200e6a3028b2f4cbeea9dd08554e11e960` (2026-11-26, `Merge pull request #688 from cryptomator/feature/guided-s3`).
- Android app license: GNU GPLv3. See `LICENSE.txt`. Original copyright and license headers are kept.
- The launcher name is **Cryptomator fork**. The application id is `org.cryptomator.fork`, so it installs beside the official app (`org.cryptomator`). The Java package names stay `org.cryptomator.*`; Android installs side by side based on the application id. File-provider and documents-provider authorities use that id.
- cryptolib 2.2.0 is imported, unmodified, under `upstream/cryptolib` (AGPLv3). Cloud access lives in this app, under `data/src/**/cloud`, which is what Cryptomator for Android uses instead of a separate CloudAccess repository.
- The original project readme is preserved as `UPSTREAM.md`.
