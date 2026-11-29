# Quoinlatch Desktop

Quoinlatch is an unofficial fork of Cryptomator. Almost all of the code in this directory is the original Cryptomator desktop source, written by Skymatic GmbH and the Cryptomator contributors. It is not original work of the Quoinlatch publisher. This tree is a modified version of https://github.com/cryptomator/cryptomator at `84505d138a74260545ee7a8e8f80263bf4f7d3b0`. This fork only added a new name and icon, a Baidu Netdisk folder preset, and an optional OpenPGP key-file layer on top of Cryptomator’s existing encryption. Full attribution is in [../CREDITS.md](../CREDITS.md).

Quoinlatch is not affiliated with, endorsed by, or supported by Skymatic GmbH or the Cryptomator project. This tree is GPLv3 only (`LICENSE.txt`, `NOTICE`). It does not offer Skymatic's commercial license. There is no warranty.

This directory is a separate source tree from the Android app at the repository root. They can be split into two repositories later. They do not share a build.

Java packages stay `org.cryptomator.*` because that is the upstream layout. The window title, desktop name, and icon are Quoinlatch. Settings are stored under `~/.config/Quoinlatch`, not the official app's directory.

## Vault format and OpenPGP

Creating a vault still writes `masterkey.cryptomator` and `vault.cryptomator` with the existing password KDF. An official Cryptomator app can open the vault with the password or the recovery key.

Optionally, the create-vault screen can also save an OpenPGP key file:

1. This computer keeps an AES-256-GCM wrap of the raw masterkey under `~/.config/Quoinlatch/keyfile-unlock/`.
2. The file you save is an OpenPGP message of the 32-byte secret that opens that wrap, encrypted to an RSA-3072 key.
3. The secret key is generated on this computer and is itself encrypted with the passphrase you choose.
4. Unlocking with the key file requires that passphrase. The password still unlocks the vault without the key file.

Hub vaults are unchanged. Key material is not logged.

The OpenPGP code uses Bouncy Castle `bcpg-jdk18on` 1.78.1.

## Cloud locations

Desktop Quoinlatch does not embed Dropbox, Google, Microsoft, Box, pCloud, S3, WebDAV, or Baidu HTTP clients, and it does not ship their production OAuth secrets. A vault is a folder. The add-vault screen offers the upstream location presets when those sync folders exist:

- Dropbox
- Google Drive (Windows and macOS presets)
- OneDrive
- iCloud (Windows and macOS)
- Leitzcloud
- MEGA
- pCloud (Windows and macOS)

This fork adds Baidu Netdisk the same way: if `~/BaiduNetdisk`, `~/BaiduNetdiskDownload`, or the platform equivalent exists, it is offered as a folder. Any other location, including a mounted WebDAV directory or an S3 filesystem mount, is chosen with the normal folder picker. No new cloud API was added.

## Build

Requirements: JDK 27. On Linux, `JAVA_HOME` must point at that JDK.

```bash
export JAVA_HOME=/path/to/jdk-27
./mvnw -B -Dtest=org.cryptomator.common.keyfile.KeyFileVaultServiceTest test
./mvnw -B package -DskipTests
```

Linux AppImage: `dist/linux/appimage/build.sh`. It downloads JavaFX jmods and appimagetool. The AppImage is not signed. Some desktop environments will warn.

A `.deb` can be produced with `jpackage --type deb` after `package`. There is no upstream `.rpm` script. `jpackage --type rpm` needs `rpmbuild`, which this environment may not have.

Windows `.exe` and a portable zip need a Windows JDK and WiX. Those tools are not on this Linux machine. `dist/win` is the upstream WiX input, retargeted so a future build does not write `SOFTWARE\Skymatic GmbH\Cryptomator`. It was not built here. Windows SmartScreen will warn on an unsigned or self-signed installer.

macOS `.dmg` must be built on a Mac with `dist/mac/dmg/build.sh`. Do not invent a codesign identity. An unsigned app is blocked by Gatekeeper. This tree does not contain a `.dmg`.
