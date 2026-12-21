// Top-level build file for the Hingoli Connect multi-module Android workspace.
// AGP 9.5+ provides built-in Kotlin support; org.jetbrains.kotlin.android is no longer required.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
}
