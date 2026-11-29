# Imported cryptolib

This directory is an unmodified import of [cryptomator/cryptolib](https://github.com/cryptomator/cryptolib) tag `2.2.0` (`cc946dd1f6127611d70e7b16ecba2d412a312bb1`).

cryptolib is licensed under the GNU Affero General Public License v3. See `LICENSE.txt`. Copyright remains with Sebastian Stenzel and the Cryptomator authors. No license headers in this tree were removed, and this fork does not change the library.

The Android app still compiles against the published Maven artifact `org.cryptomator:cryptolib:2.2.0`, which is the version Cryptomator for Android declares. The key-file unlock added by this fork wraps the existing 64-byte masterkey outside cryptolib, so the password-encrypted `masterkey.cryptomator` file is unchanged.
