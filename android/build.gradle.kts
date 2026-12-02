// AGP 9 bundles an older Kotlin Gradle Plugin; supabase-kt 3.9.0 is built with Kotlin 2.4.21,
// so the KGP on the build classpath is forced to 2.4.21 (see AGP 9 release notes).
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
