buildscript {
    dependencies {
        // Aligne le Kotlin intégré à AGP sur la version du plugin Compose.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
