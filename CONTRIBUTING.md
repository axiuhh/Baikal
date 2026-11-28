# Contributing

Bug reports and feature requests are welcome as [issues](https://github.com/axiuhh/Baikal/issues). Please search for an existing one first, and include your Baikal version (from **More → About**), your device and Android version.

Baikal doesn't include or make extensions: problems with an extension go to whoever maintains it.

## Code

Pull requests are welcome. Before opening one:

- Build it: `./gradlew :app:assembleDebug`
- Format it: `./gradlew spotlessApply`, and check with `./gradlew spotlessCheck`
- Test it: `./gradlew testDebugUnitTest`

Building needs JDK 17 and the Android SDK (compile SDK 37). Keep a pull request to one change, and describe what it does and how you tested it.

### Strings

New user-visible strings go in `i18n-aniyomi/src/commonMain/moko-resources/base/strings.xml`.

## Maintaining Baikal

**Builds.** Every push to `main` builds Baikal on GitHub Actions. Once the repository has its signing key, the build is signed and published as the **Baikal (latest)** pre-release under Releases; pushing a `v*` tag makes a draft release. The key goes in four repository secrets (Settings → Secrets and variables → Actions): `SIGNING_KEY` (the keystore file, base64-encoded), `ALIAS`, `KEY_STORE_PASSWORD` and `KEY_PASSWORD`. Keep a copy of the keystore somewhere safe: without it, updates can't install over existing installs.

**Aniyomi's fixes.** The *Sync from Aniyomi* workflow checks `aniyomiorg/aniyomi` daily (or when run from the Actions tab) and opens a pull request merging what's new, with new library versions — like the player's mpv — listed at the top. Merging it is all it takes; the push to `main` then builds a fresh Baikal. Where Aniyomi changed the same lines as Baikal, it opens an issue listing the files instead. It needs **Allow GitHub Actions to create and approve pull requests** (Settings → Actions → General); when Aniyomi changes its workflow files, also a token with the `workflow` scope saved as the secret `SYNC_TOKEN`.
