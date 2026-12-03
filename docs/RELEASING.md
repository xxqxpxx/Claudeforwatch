# Releasing the Android apps

Covers `android/wear` (Wear OS app) and `android/phone` (phone companion). The watchOS app is
signed through Xcode; see `apple/README.md`.

## What may be released

Only the `store` flavor (`com.claudeforwatch`, API-key sign-in). The `personal` flavor uses
Anthropic's private Claude Code sign-in and must never be published (`docs/PROTOCOL.md` §1.2).

## Version

Both apps share one version, set in `android/gradle.properties`:

```properties
cfw.versionName=1.0.1
cfw.versionCode=101
```

`versionCode` is derived per module because Play needs distinct codes:
phone = `cfw.versionCode * 10 + 1`, watch = `cfw.versionCode * 10 + 2`.

For a release: bump both values, add a section to `CHANGELOG.md`, commit.

## Signing

No keystore, password or alias is stored in this repository. The build reads them from
environment variables, or from `android/keystore.properties` when a variable is not set:

| Environment variable | `keystore.properties` key | Meaning |
| --- | --- | --- |
| `CFW_KEYSTORE_FILE` | `storeFile` | Keystore path, relative to `android/` or absolute |
| `CFW_KEYSTORE_PASSWORD` | `storePassword` | Keystore password |
| `CFW_KEY_ALIAS` | `keyAlias` | Key alias |
| `CFW_KEY_PASSWORD` | `keyPassword` | Key password |

`keystore.properties`, `*.jks` and `*.keystore` are gitignored. Without a keystore the release
build still runs but the APK is left unsigned.

**`:wear` and `:phone` must be signed with the same key.** The Wear Data Layer only delivers
messages between apps with the same application ID and signing key, so the phone companion
cannot reach a watch app signed with a different one.

Create a keystore once and keep it, and its passwords, somewhere safe outside the repository.
A lost keystore cannot be recovered, and updates to an installed app must be signed with the
same key:

```sh
keytool -genkeypair -v -keystore cfw-release.jks -alias cfw \
  -keyalg RSA -keysize 4096 -validity 10000
```

Local example (`android/keystore.properties`, never committed):

```properties
storeFile=/absolute/path/to/cfw-release.jks
storePassword=…
keyAlias=cfw
keyPassword=…
```

In CI, store the four values as secrets and export them as the `CFW_*` variables; decode the
keystore from a base64 secret into a temporary file and point `CFW_KEYSTORE_FILE` at it. No CI
workflow is checked in.

## Build

```sh
cd android
./gradlew :core:test
./gradlew :wear:lintStoreRelease :phone:lintStoreRelease   # lint failures abort the build
./gradlew :wear:assembleStoreRelease :phone:assembleStoreRelease
# or app bundles for Play:
./gradlew :wear:bundleStoreRelease :phone:bundleStoreRelease
```

Outputs: `wear/build/outputs/apk/store/release/` and `phone/build/outputs/apk/store/release/`
(`…/bundle/storeRelease/` for bundles). Release builds are R8-minified with resource shrinking.

Check the signature before distributing:

```sh
apksigner verify --print-certs wear/build/outputs/apk/store/release/*.apk
apksigner verify --print-certs phone/build/outputs/apk/store/release/*.apk
```

Both must print the same certificate digest.
