# IntelliJ IDEA setup — Mob Battle

The project is configured for **Gradle 8.8** and a **Java 17 compilation toolchain**.

## What is downloaded automatically

1. `gradlew.bat` / `gradlew` bootstraps the official Gradle 8.8 Wrapper JAR from `https://raw.githubusercontent.com/gradle/gradle/v8.8.0/gradle/wrapper/gradle-wrapper.jar` when the JAR is not present. The bootstrap script verifies the official SHA-256 before executing it.
2. The Wrapper reads `gradle/wrapper/gradle-wrapper.properties`, downloads the pinned `gradle-8.8-bin.zip` distribution and verifies its SHA-256.
3. `settings.gradle` applies the Foojay toolchain resolver. The Java toolchain requested by `build.gradle` is Java 17; Gradle can provision it when it is not installed locally.
4. ForgeGradle and the Minecraft/Forge dependencies are resolved during Gradle sync/build. Internet access is required on first use.

## Import into IntelliJ IDEA

1. Extract the archive.
2. Open the extracted project root — the directory containing `settings.gradle` and `build.gradle`.
3. Import/sync it as a Gradle project.
4. In the Gradle settings, use **Gradle Wrapper** (`gradle-wrapper.properties`) rather than a locally installed Gradle.
5. Set the Gradle JVM to IntelliJ's bundled JetBrains Runtime or an installed JDK 17/21. Gradle itself needs a JVM to start; the Java 17 compiler toolchain is resolved separately by Foojay.
6. Wait for the first Gradle sync to finish downloading Gradle and dependencies.

## Windows one-click bootstrap

Run `setup-idea.bat` from the extracted project folder. It invokes the wrapper, prints the selected Gradle version, and runs `test`. If launched outside IntelliJ IDEA, a Java runtime must be available through `JAVA_HOME` or `PATH`; when launched by IntelliJ's Gradle integration, use the configured Gradle JVM.

## Commands

```bat
gradlew.bat test
gradlew.bat build
```

The Linux/macOS equivalents are `./gradlew test` and `./gradlew build`.

## Pinned upstream checksums

- Gradle 8.8 binary distribution: `a4b4158601f8636cdeeab09bd76afb640030bb5b144aafe261a5e8af027dc612`
- Gradle 8.8 Wrapper JAR: `cb0da6751c2b753a16ac168bb354870ebb1e162e9083f116729cec9c781156b8`

The values are published by Gradle at <https://gradle.org/release-checksums/>.
