buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.2.0")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.22")
        classpath("com.detekt.detekt:detekt-gradle-plugin:1.23.0")
        classpath("com.diffplug.spotless:spotless-gradle-plugin:6.25.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
}

allprojects {
    configurations {
        all {
            resolutionStrategy.eachDependency {
                details ->
                    if (details.requested.group == "androidx.core" && details.requested.name == "core-ktx") {
                        details.useVersion("1.12.0")
                    }
            }
        }
    }
}