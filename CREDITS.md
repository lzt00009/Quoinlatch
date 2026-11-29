# Credits

Quoinlatch is an unofficial fork of the original Cryptomator code. Almost all of the code in this repository is that original source, written by Skymatic GmbH and the Cryptomator contributors. It is not original work of the Quoinlatch publisher. It is not affiliated with, endorsed by, or supported by Skymatic GmbH or the Cryptomator project. The whole of this repository is offered under the GNU GPLv3 only (`LICENSE.txt`). It does not offer Skymatic's commercial license.

This file records attribution. It is not a statement that every legal risk is closed. Copyright and trademark remain with their owners. See the end of this file.

## Upstream works

Upstream copyright headers in the imported source are kept. New files add a Quoinlatch copyright under the same GPLv3. No `AUTHORS` or `CONTRIBUTORS` file was present in the imported Android tree, the imported desktop tree, or `upstream/cryptolib`.

| Work | Source | Commit or version | License | Copyright holder |
|---|---|---|---|---|
| Cryptomator for Android | https://github.com/cryptomator/android | `7fbec3200e6a3028b2f4cbeea9dd08554e11e960` | GNU GPLv3 (`LICENSE.txt`) | Skymatic GmbH and the Cryptomator contributors, as stated in the upstream file headers |
| Cryptomator desktop | https://github.com/cryptomator/cryptomator | `develop` at `84505d138a74260545ee7a8e8f80263bf4f7d3b0` | GNU GPLv3 (`desktop/LICENSE.txt`) | Skymatic GmbH / Skymatic UG (haftungsbeschränkt) and the Cryptomator contributors, as stated in the upstream file headers |
| cryptolib, vendored | https://github.com/cryptomator/cryptolib | 2.2.0, unmodified, under `upstream/cryptolib` | GNU AGPLv3 (`upstream/cryptolib/LICENSE.txt`) | Sebastian Stenzel; cryptomator.org, as stated in the published POM |
| cryptolib, Android build | Maven `org.cryptomator:cryptolib:2.2.0` | 2.2.0 | GNU AGPLv3, as stated in that POM | Sebastian Stenzel; cryptomator.org |
| cryptolib, desktop build | Maven `org.cryptomator:cryptolib:2.4.0` | 2.4.0 | GNU AGPLv3, as stated in that POM | Sebastian Stenzel; cryptomator.org |

The historical upstream READMEs are kept, quoted, in `UPSTREAM.md` and `desktop/UPSTREAM.md`. Store links, signing fingerprints, and commercial-license wording in those copies describe the upstream projects only. They are not offers by Quoinlatch.

Other Cryptomator-project libraries used by the desktop runtime, including cryptofs, the FUSE and WebDAV adapters, and the integrations libraries, are listed with the versions Gradle or Maven resolved in `third-party/desktop-runtime.md`. Their POMs name the Cryptomator project. This fork does not offer a separate commercial license for any of them.

## Bouncy Castle

The published POMs state the Bouncy Castle Licence and, for `bcpg-jdk18on`, also the Apache License 2.0. The copyright holder stated in those POMs is The Legion of the Bouncy Castle Inc. The license text is not packaged inside the jars that were on the build classpath. The POM points to https://www.bouncycastle.org/licence.html and https://www.apache.org/licenses/LICENSE-2.0.

| Build | Artifact | Resolved version |
|---|---|---|
| Android apkstore runtime | `org.bouncycastle:bcpg-jdk18on` | 1.78.1 |
| Android apkstore runtime | `org.bouncycastle:bcutil-jdk18on` | 1.78.1 |
| Android apkstore runtime | `org.bouncycastle:bcprov-jdk18on` | 1.84 |
| Desktop runtime | `org.bouncycastle:bcpg-jdk18on`, `bcutil-jdk18on`, and `bcprov-jdk18on` | 1.78.1 |

The Android version of `bcprov-jdk18on` is 1.84 because that is the version the apkstore runtime classpath resolved, not because a different version was chosen by hand for this note.

## Every resolved third-party library

These tables were generated from the resolved classpaths and from each artifact's published POM. They were not typed from memory.

- Android: `third-party/android-apkstore-runtime.md`, from `./gradlew :presentation:dependencies --configuration apkstoreReleaseRuntimeClasspath` (184 artifacts, including AndroidX, Google Play services, the Google Drive API client, Dropbox SDK 8.0.2, Microsoft Graph 5.80.0, MinIO 9.0.3, and the pCloud SDK fork).
- Desktop: `third-party/desktop-runtime.md`, from `./mvnw dependency:list -DincludeScope=runtime` on Linux x86_64 (62 artifacts, including JavaFX 25.0.5, Jetty, Jackrabbit WebDAV, and the Cryptomator FUSE and WebDAV adapters).

Where a license requires its notice to travel with the binary, the notice and license files found inside those jars are copied under `third-party/notices/`. A jar that contained no such file has no directory there. Parent POMs are not expanded in the tables except for the JavaFX note below.

JavaFX module POMs (`org.openjfx:javafx-base` and the other `javafx-*` modules at 25.0.5) do not themselves contain a `licenses` element. Their parent POM, `org.openjfx:javafx:25.0.5`, states `GPLv2+CE`: GNU General Public License version 2 with the Classpath Exception, https://openjdk.java.net/legal/gplv2+ce.html. The copyright holder stated there is the OpenJFX mailing list. The desktop license-maven-plugin report classifies the same artifacts as `GPLv2+CE`.

Box and Baidu Netdisk do not add a vendor SDK to either classpath. Both are implemented in this tree with HTTP calls. WebDAV on Android is largely in-tree; the desktop runtime uses `org.apache.jackrabbit:jackrabbit-webdav` and `org.cryptomator:webdav-nio-adapter`.

The desktop About screen also credits Font Awesome 5.12.0 under the SIL Open Font License 1.1, from the upstream license template. That asset is not a Maven dependency.

## What this file does not do

Keeping these notices does not assign the Cryptomator trademark, the upstream signing keys, or Skymatic's commercial license to Quoinlatch. It does not mean a court would find every combination of the GPLv3 apps with the AGPLv3 cryptolib, the JavaFX GPL-2.0-with-classpath-exception, or a cloud SDK to be free of license or trademark risk. Those questions are not decided here.
