#!/usr/bin/env bash
set -euo pipefail

if [ ! -f settings.gradle.kts ] && [ ! -f settings.gradle ]; then
  cat <<'GRADLE_SETTINGS' > settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "JarvisNative"
include(":app")
GRADLE_SETTINGS
fi

if [ ! -f build.gradle.kts ] && [ ! -f build.gradle ]; then
  cat <<'GRADLE_ROOT' > build.gradle.kts
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
GRADLE_ROOT
fi

if [ ! -f gradlew ]; then
  gradle wrapper --gradle-version 8.7 --distribution-type bin
fi

chmod +x gradlew
./gradlew assembleDebug --no-daemon
