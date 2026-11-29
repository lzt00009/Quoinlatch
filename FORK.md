# Fork notice

Attribution, upstream commits, and third-party license notices are in [CREDITS.md](CREDITS.md).

Quoinlatch is an unofficial modified version of [Cryptomator for Android](https://github.com/cryptomator/android). It is not published by Skymatic GmbH, it is not endorsed by the Cryptomator project, and it is not the official app.

- Upstream commit: `7fbec3200e6a3028b2f4cbeea9dd08554e11e960` (2026-11-26).
- License of this fork, including new code: GNU GPLv3 only. See `LICENSE.txt` and `NOTICE`. Original copyright and license headers are kept on upstream files. New files add a Quoinlatch copyright under the same GPLv3.
- This fork does not offer, and cannot offer, Skymatic's commercial license.
- Launcher name: **Quoinlatch**. Application id: `app.quoinlatch.files`. Java package names remain `org.cryptomator.*` because that is the upstream source layout. Android installs this beside the official app based on the application id.
- cryptolib 2.2.0 is imported, unmodified, under `upstream/cryptolib` (AGPLv3). The app build uses the Maven artifact `org.cryptomator:cryptolib:2.2.0`. Cloud access lives in this app, under `data/src/**/cloud`.
- `UPSTREAM.md` is the upstream readme, kept for attribution. Its store links and signing fingerprint describe the original project, not Quoinlatch.
