plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

kotlin.jvmToolchain(21)

dependencies {
    implementation(project(":shared"))
    implementation(libs.compose.desktop)
    implementation(libs.compose.ui.test)
    implementation(libs.coroutines.swing)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.room.runtime)
}

compose.desktop.application.mainClass = "app.ourhome.desktop.MainKt"

tasks.register<JavaExec>("simulate") {
    group = "verification"
    description = "Runs the scenarios without a monitor and saves the screens in build/simulation."
    val screens = layout.buildDirectory.dir("simulation")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "app.ourhome.desktop.SimulationKt"
    args(screens.get().asFile.path)
    inputs.files(classpath)
    outputs.dir(screens)
}
