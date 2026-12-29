plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.ourhome"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "app.ourhome"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "app.ourhome.SignedInRunner"
    }

    buildFeatures.compose = true

    lint {
        warningsAsErrors = true
        // These fail when a library publishes a new version, with no change on our side. Updates come from Dependabot (#18).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
}

kotlin.jvmToolchain(21)

dependencies {
    implementation(project(":shared"))
    implementation(libs.activity.compose)
    implementation(libs.coroutines.core)
    implementation(libs.room.runtime)
    implementation(libs.work.runtime)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.mockwebserver)
    androidTestImplementation(libs.work.testing)
}
