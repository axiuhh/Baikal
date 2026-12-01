# Contributing

Baikal is a personal project, shared as it is. It isn't actively maintained for others, and there's
no support: issues are welcome, but there's no promise they'll be answered or fixed. Please search
for an existing one first, and include your Baikal version (from **More → About**), your device and
Android version.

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

**Releases.** Raising the version in `app/build.gradle.kts` (`versionName`, and `versionCode` by
one) and pushing it to `main` builds Baikal on GitHub Actions, signs it, and publishes it as the
latest release, **Baikal vX.Y.Z**. The release notes are that version's section of
[CHANGELOG.md](CHANGELOG.md), so add a `## [X.Y.Z]` section there in the same push. Other pushes
don't build. A build can also be run by hand from Actions → CI: on `main` it republishes that
version's release; on a `release/*` branch it builds a signed preview to try out, kept with the run
(under its Artifacts) and not published.

The signing key goes in four repository secrets (Settings → Secrets and variables → Actions):
`SIGNING_KEY` (the keystore file, base64-encoded), `ALIAS`, `KEY_STORE_PASSWORD` and `KEY_PASSWORD`.
Keep a copy of the keystore somewhere safe: without it, updates can't install over existing
installs.

**Aniyomi's fixes.** The *Sync from Aniyomi* workflow checks `aniyomiorg/aniyomi` daily (or when run from the Actions tab) and opens a pull request merging what's new, with new library versions — like the player's mpv — listed at the top. Merge it, then raise the version to release Baikal with the fixes. Where Aniyomi changed the same lines as Baikal, it opens an issue listing the files instead. It needs **Allow GitHub Actions to create and approve pull requests** (Settings → Actions → General); when Aniyomi changes its workflow files, also a token with the `workflow` scope saved as the secret `SYNC_TOKEN`.
