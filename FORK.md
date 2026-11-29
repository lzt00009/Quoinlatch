# Fork notice

Quoinlatch is an unofficial fork of the original Cryptomator code. Almost all of the code in this repository is that original source, written by Skymatic GmbH and the Cryptomator contributors. It is not original work of the Quoinlatch publisher. The Android app is a modified version of https://github.com/cryptomator/android at `7fbec3200e6a3028b2f4cbeea9dd08554e11e960`. The desktop app in `desktop/` is a modified version of https://github.com/cryptomator/cryptomator at `84505d138a74260545ee7a8e8f80263bf4f7d3b0`. This fork only added a new name and icon, a Baidu Netdisk location, and an optional OpenPGP key-file layer on top of Cryptomator’s existing encryption. Full attribution is in [CREDITS.md](CREDITS.md).

It is not published by Skymatic GmbH, it is not endorsed by the Cryptomator project, and it is not the official app.

- Upstream commit: `7fbec3200e6a3028b2f4cbeea9dd08554e11e960` (2026-11-26).
- License of this fork, including new code: GNU GPLv3 only. See `LICENSE.txt` and `NOTICE`. Original copyright and license headers are kept on upstream files. New files add a Quoinlatch copyright under the same GPLv3.
- This fork does not offer, and cannot offer, Skymatic's commercial license.
- Launcher name: **Quoinlatch**. Application id: `app.quoinlatch.files`. Java package names remain `org.cryptomator.*` because that is the upstream source layout. Android installs this beside the official app based on the application id.
- cryptolib 2.2.0 is imported, unmodified, under `upstream/cryptolib` (AGPLv3). The app build uses the Maven artifact `org.cryptomator:cryptolib:2.2.0`. Cloud access lives in this app, under `data/src/**/cloud`.
- `UPSTREAM.md` is the upstream readme, kept for attribution. Its store links and signing fingerprint describe the original project, not Quoinlatch.
