# Build notes

The project is configured for compile/target SDK 36, min SDK 24, Java 17, Android Gradle Plugin 9.5.0 and Gradle 9.6.0. Use a compatible Android Studio release and install Platform 36 / Build Tools 36.x.

The project has no generated APK and no vendored Gradle wrapper JAR. `gradlew` is a small bootstrap script which downloads the official Gradle 9.6.0 binary distribution when run in an environment with `curl`, `unzip` and network access. Alternatively, install Gradle 9.6.0 and run `gradle assembleDebug`.

No build was run during project generation because this workspace does not contain Android SDK platforms or Gradle. Resolve any environment-specific build warnings in Android Studio before installing on a rooted device.


Official references:
- https://developer.android.com/build/releases/gradle-plugin
- https://developer.android.com/google/play/requirements/target-sdk
