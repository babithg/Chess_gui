// The rules engine is a plain Kotlin (JVM) build, so it can be built and tested
// without the Android SDK:  gradle -p engine test   (from the android/ folder)
// The Android app pulls it in as an included build (see ../settings.gradle.kts).
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "engine"
