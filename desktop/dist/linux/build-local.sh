#!/bin/bash
# Build a Linux app-image, .deb, and .rpm from an already packaged tree.
# Run from anywhere. Requires JDK 27 in JAVA_HOME and a prior ./mvnw package.
set -euo pipefail
cd "$(dirname "$0")"
ROOT="$(cd ../../.. && pwd)"
if [ -z "${JAVA_HOME:-}" ]; then echo "JAVA_HOME is not set"; exit 1; fi
CPU_ARCH="$(uname -m)"
JAVAFX_VERSION=25.0.5
JAVAFX_ARCH="x64"
JAVAFX_JMODS_SHA256='fbb768a16c23a453c420ba55bbc2a689c708bc6456ef77c1e4f69823b95f9e9f'
if [ "${CPU_ARCH}" = "aarch64" ]; then
	JAVAFX_ARCH="aarch64"
	JAVAFX_JMODS_SHA256='c85722f3f26059e1bbe689bb8ada4434dfaf68fa9fc8e64bac6a95da1828de01'
fi
WORKDIR="${ROOT}/desktop/dist/linux/build"
rm -rf "${WORKDIR}"
mkdir -p "${WORKDIR}"
cd "${WORKDIR}"
cp "${ROOT}/desktop/target/cryptomator-"*.jar "${ROOT}/desktop/target/mods/"
curl -fsSL "https://download2.gluonhq.com/openjfx/${JAVAFX_VERSION}/openjfx-${JAVAFX_VERSION}_linux-${JAVAFX_ARCH}_bin-jmods.zip" -o openjfx-jmods.zip
echo "${JAVAFX_JMODS_SHA256}  openjfx-jmods.zip" | sha256sum --check
mkdir -p openjfx-jmods
unzip -o -j openjfx-jmods.zip '*/javafx.base.jmod' '*/javafx.controls.jmod' '*/javafx.fxml.jmod' '*/javafx.graphics.jmod' -d openjfx-jmods
JMOD_PATHS="openjfx-jmods"
if ! "${JAVA_HOME}/bin/jlink" --help | grep -q "Linking from run-time image enabled"; then
	JMOD_PATHS="${JAVA_HOME}/jmods:${JMOD_PATHS}"
fi
"${JAVA_HOME}/bin/jlink" \
	--output runtime \
	--module-path "${JMOD_PATHS}" \
	--add-modules java.base,java.desktop,java.instrument,java.logging,java.naming,java.net.http,java.scripting,java.sql,java.xml,javafx.base,javafx.graphics,javafx.controls,javafx.fxml,jdk.crypto.cryptoki,jdk.crypto.ec,jdk.unsupported,jdk.security.auth,jdk.accessibility,jdk.management.jfr,jdk.net,java.compiler \
	--strip-native-commands \
	--no-header-files \
	--no-man-pages \
	--strip-debug \
	--compress zip-0
COMMON_OPTS=(
	--runtime-image runtime
	--input "${ROOT}/desktop/target/libs"
	--module-path "${ROOT}/desktop/target/mods"
	--module org.cryptomator.desktop/org.cryptomator.launcher.Cryptomator
	--name Quoinlatch
	--vendor Quoinlatch
	--copyright "(C) 2026 Quoinlatch contributors"
	--app-version 1.20.0
	--icon "${ROOT}/desktop/dist/linux/resources/Quoinlatch.png"
	--java-options "--enable-preview"
	--java-options "--enable-native-access=javafx.graphics,org.cryptomator.frontend.fuse,org.cryptomator.jfuse.linux.amd64,org.cryptomator.jfuse.linux.aarch64,org.purejava.appindicator"
	--java-options "-Xss5m"
	--java-options "-Xmx256m"
	--java-options "-Dfile.encoding=utf-8"
	--java-options "-Djava.net.useSystemProxies=true"
	--java-options "-Dcryptomator.settingsPath=@{userhome}/.config/Quoinlatch/settings.json"
	--java-options "-Dcryptomator.p12Path=@{userhome}/.config/Quoinlatch/key.p12"
	--java-options "-Dcryptomator.ipcSocketPath=@{userhome}/.config/Quoinlatch/ipc.socket"
	--java-options "-Dcryptomator.logDir=@{userhome}/.local/share/Quoinlatch/logs"
	--java-options "-Dcryptomator.mountPointsDir=@{userhome}/.local/share/Quoinlatch/mnt"
	--java-options "-Dcryptomator.showTrayIcon=true"
	--java-options "-Dcryptomator.disableUpdateCheck=true"
	--java-options "-Dcryptomator.appVersion=1.20.0"
	--java-options "-Dcryptomator.hub.enableTrustOnFirstUse=true"
)
"${JAVA_HOME}/bin/jpackage" --type app-image --dest appdir "${COMMON_OPTS[@]}"
mkdir -p appdir/Quoinlatch/usr/share/icons/hicolor/512x512/apps
cp "${ROOT}/desktop/dist/linux/resources/Quoinlatch.png" appdir/Quoinlatch/usr/share/icons/hicolor/512x512/apps/Quoinlatch.png
cp "${ROOT}/desktop/dist/linux/common/org.cryptomator.Cryptomator.desktop" appdir/Quoinlatch/lib/Quoinlatch.desktop || true
"${JAVA_HOME}/bin/jpackage" --type deb --dest packages "${COMMON_OPTS[@]}" --linux-deb-maintainer "Quoinlatch contributors <nobody@localhost>" --linux-app-release 1 --linux-menu-group Utility
"${JAVA_HOME}/bin/jpackage" --type rpm --dest packages "${COMMON_OPTS[@]}" --linux-app-release 1 --linux-menu-group Utility || echo "RPM_FAILED"
# AppImage from the app-image. Not an official update feed.
mv appdir/Quoinlatch Quoinlatch.AppDir
cp "${ROOT}/desktop/dist/linux/appimage/resources/AppDir/bin/cryptomator.sh" Quoinlatch.AppDir/bin/cryptomator.sh
chmod +x Quoinlatch.AppDir/bin/cryptomator.sh
ln -sfn bin/cryptomator.sh Quoinlatch.AppDir/AppRun
curl -fsSL "https://github.com/AppImage/appimagetool/releases/download/1.9.1/appimagetool-${CPU_ARCH}.AppImage" -o /tmp/appimagetool.AppImage
chmod +x /tmp/appimagetool.AppImage
ARCH="${CPU_ARCH}" /tmp/appimagetool.AppImage Quoinlatch.AppDir "quoinlatch-1.20.0-${CPU_ARCH}.AppImage" || echo "APPIMAGE_FAILED"
ls -lh packages quoinlatch-*.AppImage 2>/dev/null || true
