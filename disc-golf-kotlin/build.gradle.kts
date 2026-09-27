// Top-level build file. AGP 9 compiles Kotlin itself (built-in Kotlin), so only the
// Compose compiler plugin is declared alongside it.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
