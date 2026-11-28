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
