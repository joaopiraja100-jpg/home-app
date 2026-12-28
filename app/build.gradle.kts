plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.openapi) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

subprojects {
    apply(plugin = rootProject.libs.plugins.ktlint.get().pluginId)
    apply(plugin = rootProject.libs.plugins.detekt.get().pluginId)

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version = rootProject.libs.versions.ktlint.get()
        filter { exclude { it.file.path.contains("/build/") } }
    }
    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file("config/detekt.yml"))
        source.setFrom(fileTree("src") { include("**/*.kt") })
    }
}

tasks.register("checkAll") {
    group = "verification"
    description = "Everything a pull request needs, except the Android emulator."
    dependsOn(
        ":shared:ktlintCheck",
        ":android:ktlintCheck",
        ":desktop:ktlintCheck",
        ":shared:detekt",
        ":android:detekt",
        ":desktop:detekt",
        ":shared:checkStrings",
        ":shared:checkUseCases",
        ":shared:checkLayers",
        ":shared:jvmTest",
        ":shared:koverVerify",
        ":shared:koverVerifyJvm",
        ":shared:koverLog",
        ":shared:koverHtmlReport",
        ":desktop:simulate",
        ":android:lintDebug",
        ":android:assembleDebug",
        ":android:assembleDebugAndroidTest",
    )
}
