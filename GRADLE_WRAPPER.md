# Gradle Wrapper

This repo ships `gradle/wrapper/gradle-wrapper.properties` (Gradle **8.9**), but the
binary `gradle-wrapper.jar` and the `gradlew` / `gradlew.bat` launcher scripts are
**not committed** (they are environment-specific and binary).

Generate them once after cloning, using a locally installed Gradle:

```bash
# From the project root. Requires Gradle 8.x on your PATH (or use Android Studio,
# which bundles a compatible Gradle and will offer to generate the wrapper for you).
gradle wrapper --gradle-version 8.9 --distribution-type bin
```

This creates:

```
gradlew
gradlew.bat
gradle/wrapper/gradle-wrapper.jar
gradle/wrapper/gradle-wrapper.properties   (already present)
```

After that you can build with `./gradlew assembleDebug` (or `gradlew.bat assembleDebug`
on Windows) without a system Gradle install.

> Tip: Opening the project in **Android Studio** is the easiest path — it detects the
> wrapper properties, downloads Gradle 8.9, generates the wrapper, and syncs
> automatically.
