# Memoise releases

## Configure release signing

The tag-triggered GitHub Actions workflow builds a signed APK when a tag matching `v*` is pushed. Before the first release, create a dedicated Memoise release keystore and add these repository Actions secrets:

| Secret | Value |
| --- | --- |
| `MEMOISE_KEYSTORE` | Base64-encoded Memoise `.jks` keystore, without line breaks |
| `MEMOISE_KEYSTORE_PASSWORD` | Keystore password |
| `MEMOISE_KEY_PASSWORD` | Signing key password |
| `MEMOISE_KEY_ALIAS` | Signing key alias |

For example, encode the keystore on Linux with `base64 -w 0 memoise-release.jks`. Keep the keystore and `keystore.properties` out of Git, and store a secure backup of the keystore. Memoise's release key must remain stable for APK updates.

The workflow installs Android SDK platform 37.0 and Build Tools 37.0.0, builds `:app:assembleRelease`, verifies the APK signature, then publishes a tag-named APK and SHA-256 checksum to a GitHub Release. The project does not configure an external native build, so CMake is not required.

## Publish a release

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Commit and push the version change and release workflow to `main`.
3. Create and push a version tag, for example:

   ```sh
   git tag -a v0.1.1 -m "Memoise 0.1.1"
   git push origin v0.1.1
   ```

The workflow creates the GitHub Release if it does not exist. If that tag already has a release, it replaces the APK and checksum assets.
