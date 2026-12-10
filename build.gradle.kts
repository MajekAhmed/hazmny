// Root build script for Hazmny (حزمنى).
// Plugin versions come from gradle/libs.versions.toml (the single source of versions).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.kapt) apply false
}

// Keep androidx.core on a version that needs no newer compileSdk than the
// dependencies around it: nothing here needs the newer core.
allprojects {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "androidx.core" && requested.name == "core-ktx") {
                useVersion("1.12.0")
            }
        }
    }
}
