// Root build script for Hazmny (حزمنى).
// Plugin versions come from gradle/libs.versions.toml (the single source of versions).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless)
}

// The app module formats its own build file; this covers the root Gradle scripts.
spotless {
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("0.50.0")
    }
}

// Keep androidx.core in the range that is compatible with compileSdk 34.
allprojects {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "androidx.core" && requested.name == "core-ktx") {
                useVersion("1.12.0")
            }
        }
    }
}
