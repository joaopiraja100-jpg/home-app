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
    implementation(libs.ktor.client.okhttp)
    implementation(libs.serialization.json)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.room.runtime)
}

compose.desktop.application.mainClass = "app.ourhome.desktop.MainKt"

val apiFolder = file("../../api")
val simulationServer: File = apiFolder.resolve("build/simulation")

val buildSimulationServer =
    tasks.register<Exec>("buildSimulationServer") {
        description = "Builds the API as the simulation runs it. It needs Go."
        workingDir = apiFolder
        commandLine("go", "build", "-o", simulationServer.path, "./cmd/simulation")
        inputs.files(fileTree(apiFolder) { exclude("build", "test") })
        outputs.file(simulationServer)
    }

tasks.register<JavaExec>("simulate") {
    group = "verification"
    description = "Runs the scenarios without a monitor, with the real API, and saves the screens and the logs in build/simulation."
    dependsOn(buildSimulationServer)
    val screens = layout.buildDirectory.dir("simulation")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "app.ourhome.desktop.SimulationKt"
    args(screens.get().asFile.path, simulationServer.path)
    inputs.files(classpath, simulationServer)
    outputs.dir(screens)
}
