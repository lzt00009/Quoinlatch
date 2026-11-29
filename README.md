# Quoinlatch

Quoinlatch is an unofficial fork of Cryptomator. Almost all of the code in this repository is the original Cryptomator source, written by Skymatic GmbH and the Cryptomator contributors. It is not original work of the Quoinlatch publisher. The Android app is a modified version of https://github.com/cryptomator/android at `7fbec3200e6a3028b2f4cbeea9dd08554e11e960`. The desktop app in `desktop/` is a modified version of https://github.com/cryptomator/cryptomator at `84505d138a74260545ee7a8e8f80263bf4f7d3b0`. This fork only added a new name and icon, a Baidu Netdisk location, and an optional OpenPGP key-file layer on top of Cryptomator’s existing encryption. Full attribution is in [CREDITS.md](CREDITS.md).

Quoinlatch is not affiliated with, endorsed by, or supported by Skymatic GmbH or the Cryptomator project. It is not the official app. This repository is GPLv3 only (see `LICENSE.txt` and `NOTICE`). It does not offer Skymatic's commercial license. There is no warranty, to the extent permitted by law.

This repository is a monorepo of two separate apps that can later be split into two repositories. The Android app is the repository root. The desktop app is `desktop/` and is documented in `desktop/README.md`. They do not share a build.

The installed application id is `app.quoinlatch.files`. Java package names in the upstream source still start with `org.cryptomator` because that is the structure of the code this fork modifies. The launcher name, icon, and notification channel are Quoinlatch.

## Build

Requirements: JDK 21, Android SDK platform 37, build-tools 37.0.0. Put the SDK path in `local.properties` (gitignored):

```
sdk.dir=/path/to/android-sdk
```

```bash
./gradlew assembleApkstoreDebug
./gradlew assembleApkstoreRelease
```

Debug APK:

`presentation/build/outputs/apk/apkstore/debug/presentation-apkstore-debug.apk`

Release APK (signed only when you supply a keystore that is not committed):

```bash
keytool -genkeypair -keystore signing/quoinlatch-release.jks \
  -alias quoinlatch -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$RELEASE_STORE_PASSWORD" -keypass "$RELEASE_KEY_PASSWORD" \
  -dname "CN=Quoinlatch, OU=Unofficial, O=Quoinlatch, C=US"
export RELEASE_STORE_PASSWORD=...
export RELEASE_KEY_PASSWORD=...
./gradlew assembleApkstoreRelease
```

`signing/`, `*.jks`, `.env`, and `local.properties` are gitignored. Do not commit a keystore or a password.

The APKs from `assembleApkstoreDebug` and `assembleApkstoreRelease` are the sideload builds. Their corresponding source is this repository at the commit you built.

## Cloud locations

The apkstore build shows every cloud family already implemented upstream, plus Baidu Netdisk:

- Local storage
- WebDAV, including the upstream presets (Nextcloud, ownCloud, and the others)
- S3, including the upstream presets
- Google Drive
- Dropbox
- OneDrive
- SharePoint
- pCloud
- Box
- Baidu Netdisk

No new cloud protocol was added beyond Baidu, which was added in this fork. F-Droid and Accrescent flavors still omit Google Drive, and the lite flavor still omits API-key clouds. That matches upstream. The sideload apkstore flavor does not.

Each OAuth provider needs an application that you register yourself. Copy `.env.example` to `.env` and fill in only your own client id and secret. Nothing in this tree is a production client id or secret from Cryptomator or Skymatic. Live sign-in stays disabled until those values are present at build time.

Register the Baidu redirect URI exactly: `quoinlatch://oauth`

Provider terms still apply to your own API app. Brand rules for Dropbox, Google, Microsoft, Box, pCloud, and Baidu forbid presenting your client as the official client of that provider. This fork does not ship their logos as if Quoinlatch were that provider. I did not find a clause that flatly bans an unofficial client which uses the developer's own registered app; that is not a legal opinion, and you should read the current developer terms before publishing a client.

## Key file and OpenPGP

Creating a vault still asks for a password and still writes a normal `masterkey.cryptomator` and `vault.cryptomator`. The password KDF is unchanged. An official Cryptomator app can open the vault with the password or the recovery key.

Optionally, you can also save an OpenPGP key file:

1. The app keeps an AES-256-GCM wrap of the raw masterkey on this device only. That wrap is the earlier device key-file layer.
2. The file you save is an OpenPGP message (AES-256, integrity protected) of the 32-byte secret that opens that wrap. It is encrypted to an RSA-3072 key.
3. The secret key is generated on the device, or imported, and is itself encrypted with the passphrase you choose. It is stored only in the app's private files.
4. Unlocking with the key file requires that passphrase-protected private key. A wrong passphrase or a wrong file is rejected. Key material is not logged.

Hub vaults do not get this option. If you only have the key file and the private key, you still need the on-device wrap; the password remains the portable secret that official Cryptomator understands.

The OpenPGP code uses Bouncy Castle `bcpg-jdk18on` 1.78.1 (Bouncy Castle licence, which is MIT-style, plus Apache-2.0 for its bzip helper).

## Tests

```bash
./gradlew :util:testApkstoreDebugUnitTest --tests org.cryptomator.util.crypto.KeyFileMasterkeyCipherTest --tests org.cryptomator.util.crypto.OpenPgpKeyFilesTest
./gradlew :data:testApkstoreDebugUnitTest --tests org.cryptomator.data.cloud.baidu.BaiduApiTest
./gradlew :presentation:testApkstoreDebugUnitTest --tests org.cryptomator.presentation.model.ApkstoreCloudCatalogTest
```

## Modified version

Under GPLv3 section 5, this is a modified version of Cryptomator for Android. Changes include the name and icon, the Baidu cloud provider, the on-device key-file wrap, and the OpenPGP key-file layer. Upstream files keep their original license headers. New files carry a Quoinlatch copyright and the GPLv3.
