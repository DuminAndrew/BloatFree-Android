// Top-level build file. Common configuration lives in the version catalog
// (gradle/libs.versions.toml) and in the module-level app/build.gradle.kts.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.compose.compiler) apply false
    // Static analysis / formatting. Applied per-module below.
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}
