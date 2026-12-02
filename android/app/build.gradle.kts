import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Machine-local config (gitignored). Missing file or keys must not break the build.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

/** `-PKEY=...` (or env ORG_GRADLE_PROJECT_KEY) wins over local.properties, which wins over [default]. */
fun configValue(key: String, default: String = ""): String =
    (providers.gradleProperty(key).orNull ?: localProperties.getProperty(key))
        ?.trim().takeUnless { it.isNullOrEmpty() } ?: default

fun buildConfigString(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Debug default: the emulator reaches the local Supabase stack on the host over http (debug network config only).
val supabaseUrl = configValue("SUPABASE_URL", default = "http://10.0.2.2:54321")

android {
    namespace = "com.thanhdnv.saa"
    // Compose 1.13 / OkHttp 5.5 require compiling against API 37.1; targetSdk stays 36.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.thanhdnv.saa"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["notAnnotation"] = "com.thanhdnv.saa.e2e.E2E"

        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", buildConfigString(configValue("GOOGLE_WEB_CLIENT_ID")))
        buildConfigField("String", "SUPABASE_URL", buildConfigString(supabaseUrl))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", buildConfigString(configValue("SUPABASE_PUBLISHABLE_KEY")))
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    jvmToolchain(21)
}

// A release must reach Supabase over TLS: the http debug default must never ship. Runs before any release task, so
// a release build stops at once with this message, while debug builds never evaluate it.
val verifyReleaseSupabaseUrl = tasks.register("verifyReleaseSupabaseUrl") {
    val url = supabaseUrl
    doLast {
        if (!url.startsWith("https://", ignoreCase = true)) {
            throw GradleException(
                "Release builds need an https SUPABASE_URL, got \"$url\". Set SUPABASE_URL in local.properties " +
                    "or pass -PSUPABASE_URL=https://<project-ref>.supabase.co",
            )
        }
    }
}
tasks.named { it == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseSupabaseUrl) }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.supabase.bom))

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.googleid)

    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.ktor.client.mock)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.uiautomator)
}
