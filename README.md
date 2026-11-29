# Cryptomator fork

Unofficial personal fork of Cryptomator for Android. It keeps the GPLv3 license and the Cryptomator copyright. It is not the official app. See [FORK.md](FORK.md).

The fork adds two things:

- an optional **key file** unlock that sits beside the vault password
- **Baidu Netdisk** (百度网盘) as a cloud location, next to Dropbox, Google Drive, OneDrive, WebDAV, and S3

## Install the APK

The sideload build is the `apkstore` flavor (the same flavor upstream uses for a directly installed APK).

Debug, signed with the debug key that is already in the tree:

```bash
./gradlew assembleApkstoreDebug
```

The APK is written to:

`presentation/build/outputs/apk/apkstore/debug/presentation-apkstore-debug.apk`

Release, signed with a dedicated keystore that is not committed:

```bash
keytool -genkeypair -keystore signing/cryptomator-fork-release.jks \
  -alias cryptomator-fork -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass cryptomator-fork -keypass cryptomator-fork \
  -dname "CN=Cryptomator fork, OU=Personal, O=Unofficial fork, C=US"
./gradlew assembleApkstoreRelease
```

`signing/` is gitignored. The default store and key password is `cryptomator-fork`. Override it with Gradle properties `RELEASE_STORE_PASSWORD` and `RELEASE_KEY_PASSWORD` if you change the keystore. That password is only useful together with the keystore file on your machine.

On the phone, allow installs from your file manager and open the APK. The app appears as **Cryptomator fork** and can sit next to the official Cryptomator app.

`assembleDebug` builds every product flavor (Play, F-Droid, lite, and the sideload flavor). The APK to install for personal use is the apkstore one above.

Build requirements are the upstream ones: JDK 21, Android SDK 37, build-tools 37.0.0. Put the SDK location in `local.properties`:

```
sdk.dir=/path/to/android-sdk
```

## Key file unlock

A Cryptomator vault is still created with a password. That writes the normal `masterkey.cryptomator` and `vault.cryptomator` files. Official Cryptomator opens the vault with that password. This option does not replace or weaken that encryption.

On the set-password screen you can check **Also create a key file unlock on this device**. After the vault exists, the app generates a 32-byte key file and asks you to save it somewhere you choose (for example local storage or a password manager). The same action is on the unlock screen: type the password and tap **Save a key file for this device**.

What is stored on the phone, and only on the phone, is an AES-256-GCM encryption of the raw 64-byte masterkey. The wrapping key is HKDF-SHA256 of the key file. The file is `keyfile-unlock/<vault id>.wrap` in the app's private files directory. The key file and the wrap are not written into the vault and are not uploaded.

Later, **Unlock with key file** reads the file you saved and unwraps that on-device copy. A wrong file is rejected. Nothing about the key file or the masterkey is written to the log.

Compatibility:

- The vault in the cloud stays a normal password vault. Official Cryptomator unlocks it with the password or the recovery key. It does not know about the key file.
- The key file by itself, on another phone or in the official app, does not unlock the vault. The wrap never leaves this device.
- Changing the vault password does not rotate the raw masterkey, so an existing key file keeps working.
- Hub vaults do not get a key file. This is only for password vaults.
- If you forget the password, this fork can still unlock on the device that has the wrap, using the key file. The official app cannot. Use the recovery key shown at creation if you need a portable backup the official app understands.

## Baidu Netdisk

Baidu is a normal cloud location: sign in, then list, create, upload, download, rename, and delete vault files through Baidu's open-platform OAuth and the xpan / PCS APIs.

1. Create an application at [pan.baidu.com open platform](https://pan.baidu.com/union/console/applist) (also documented from open.baidu.com).
2. Register this redirect URI exactly: `cryptomatorfork://oauth`
3. Copy `.env.example` to `.env` and set `BAIDU_APP_KEY` and `BAIDU_SECRET_KEY` from that application. You can also export the same names in the environment. They are compiled into `BuildConfig` and are not committed.
4. Rebuild the APK. Sign-in stays disabled until those values are present. The secret is required because Baidu's token endpoint is a confidential-client exchange; it ends up in the APK you build for yourself.

The in-app sign-in opens `https://openapi.baidu.com/oauth/2.0/authorize` with scope `basic,netdisk` and exchanges the code at `https://openapi.baidu.com/oauth/2.0/token`. File calls use `https://pan.baidu.com/rest/2.0/xpan` (list, create, filemanager rename/move/delete, precreate, create) and `https://d.pcs.baidu.com/rest/2.0/pcs/superfile2` (upload parts). Downloads follow the `filemetas` dlink and send `User-Agent: pan.baidu.com` on that download only, which the dlink endpoint requires. Access tokens are not passed through the debug HTTP logger.

Most Baidu open-platform apps can only see `/apps/<your app name>/`. Put the vault in that directory if listing the drive root is rejected. Tokens are encrypted with the same on-device credential store the other clouds use.

The cloud client is covered by `BaiduApiTest`, which checks the OAuth, list, folder, upload, download, rename, and delete requests against the documented API without live credentials.

## Tests

```bash
./gradlew :util:testApkstoreDebugUnitTest --tests org.cryptomator.util.crypto.KeyFileMasterkeyCipherTest
./gradlew :data:testApkstoreDebugUnitTest --tests org.cryptomator.data.cloud.baidu.BaiduApiTest
```
