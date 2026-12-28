plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.kover)
}

kotlin {
    jvmToolchain(21)
    // Room needs an expected class for its generated code.
    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")
    android {
        namespace = "app.ourhome.shared"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 29
        androidResources.enable = true
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.coroutines.core)
            api(libs.datetime)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(project(":desktop"))
        }
    }
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspJvm", libs.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    packageOfResClass = "app.ourhome.resources"
}

kover {
    reports {
        filters.excludes {
            // Written by the Room and Compose compilers.
            classes("*_Impl*", "*DatabaseConstructor", "*ComposableSingletons*")
            packages("app.ourhome.resources")
        }
        verify.rule("Lines covered in the app") { minBound(80) }
    }
}

tasks.register<CheckStrings>("checkStrings") {
    group = "verification"
    description = "Fails when a text exists in only one of the two languages."
    english = file("src/commonMain/composeResources/values/strings.xml")
    portuguese = file("src/commonMain/composeResources/values-pt-rBR/strings.xml")
}

abstract class CheckStrings : DefaultTask() {
    @get:InputFile
    abstract val english: RegularFileProperty

    @get:InputFile
    abstract val portuguese: RegularFileProperty

    @TaskAction
    fun check() {
        val inEnglish = texts(english)
        val inPortuguese = texts(portuguese)
        val problems =
            (inEnglish.keys - inPortuguese.keys).map { "$it is missing in Brazilian Portuguese" } +
                (inPortuguese.keys - inEnglish.keys).map { "$it is missing in English" } +
                inEnglish.keys.intersect(inPortuguese.keys).filter { inEnglish[it] != inPortuguese[it] }.map {
                    "$it does not have the same items or placeholders in both languages"
                }
        if (problems.isNotEmpty()) throw GradleException(problems.joinToString("\n"))
    }

    /** Each text by name, with the number of items and the placeholders it uses. */
    private fun texts(file: RegularFileProperty): Map<String, Pair<Int, Set<String>>> {
        val root =
            javax.xml.parsers.DocumentBuilderFactory
                .newInstance()
                .newDocumentBuilder()
                .parse(file.get().asFile)
                .documentElement
        return (0 until root.childNodes.length)
            .map(root.childNodes::item)
            .filterIsInstance<org.w3c.dom.Element>()
            .associate { text ->
                val items = text.getElementsByTagName("item").length
                text.getAttribute("name") to (items to Regex("%\\d+\\$[sd]").findAll(text.textContent).map { it.value }.toSet())
            }
    }
}
