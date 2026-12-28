plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.openapi)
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
        commonMain {
            kotlin.srcDir(tasks.openApiGenerate.map { it.outputDir.dir("src/app") })
        }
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
            implementation(libs.serialization.json)
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.okhttp)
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

openApiGenerate {
    generatorName = "kotlin"
    library = "multiplatform"
    inputSpec = file("../../contract/openapi.yaml")
    outputDir = layout.buildDirectory.dir("generated/contract")
    packageName = "app.ourhome.contract"
    configOptions = mapOf("dateLibrary" to "kotlinx-datetime", "sourceFolder" to "src")
    typeMappings = mapOf("DateTime" to "Instant")
    importMappings = mapOf("Instant" to "kotlin.time.Instant")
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
            // Generated from the contract.
            packages("app.ourhome.contract")
        }
        verify.rule("Lines covered in the app") { minBound(80) }
        // Its own report, only to ask more of what sends, receives and merges the changes. See docs/testing.md.
        variant("jvm") {
            filters {
                includes {
                    packages("app.ourhome.sync")
                    classes(
                        "app.ourhome.SyncWhileOpen*",
                        "app.ourhome.tasks.domain.CompletionKt",
                        "app.ourhome.tasks.infrastructure.TaskTables",
                    )
                }
                excludes.classes("*_Impl*")
            }
            verify.rule("Lines covered in the sync") { minBound(90) }
        }
    }
}

tasks.register<CheckStrings>("checkStrings") {
    group = "verification"
    description = "Fails when a text exists in only one of the two languages."
    english = file("src/commonMain/composeResources/values/strings.xml")
    portuguese = file("src/commonMain/composeResources/values-pt-rBR/strings.xml")
}

tasks.register<CheckUseCases>("checkUseCases") {
    group = "verification"
    description = "Fails when a use case offers anything other than one operator fun invoke."
    useCases.from(fileTree("src/commonMain/kotlin") { include("**/usecases/*.kt") })
}

tasks.register<CheckLayers>("checkLayers") {
    group = "verification"
    description = "Fails when a layer imports one that is further out, or when shared/ imports a subject."
    code.set(layout.projectDirectory.dir("src/commonMain/kotlin/app/ourhome"))
}

abstract class CheckLayers : DefaultTask() {
    @get:InputDirectory
    abstract val code: DirectoryProperty

    /** What each layer cannot import. */
    private val furtherOut =
        mapOf(
            "domain" to setOf("usecases", "infrastructure", "screens"),
            "usecases" to setOf("infrastructure", "screens"),
            "infrastructure" to setOf("usecases", "screens"),
            "screens" to setOf("infrastructure"),
        )

    @TaskAction
    fun check() {
        val root = code.get().asFile
        val problems =
            root
                .walk()
                .filter { it.extension == "kt" }
                .sortedBy { it.path }
                .flatMap { file ->
                    val folders =
                        file
                            .relativeTo(root)
                            .path
                            .split(File.separator)
                            .dropLast(1)
                    imports(file)
                        .mapNotNull { (subject, layer) ->
                            problem(folders, subject, layer)
                        }.map { "${file.name}: $it. See docs/code-structure.md." }
                }.toList()
        if (problems.isNotEmpty()) throw GradleException(problems.joinToString("\n"))
    }

    /** The subject and the layer of each import, such as tasks and domain. What is outside the layers has none. */
    private fun imports(file: File) =
        file.readLines().mapNotNull { line -> Regex("^import app\\.ourhome\\.([a-z]+)\\.([a-z]+)\\..*").matchEntire(line)?.destructured }

    private fun problem(
        folders: List<String>,
        subject: String,
        layer: String,
    ): String? =
        when {
            folders.firstOrNull() == "shared" && layer in furtherOut && subject != "shared" -> "shared/ cannot import $subject"
            layer in furtherOut[folders.getOrNull(1)].orEmpty() -> "${folders[1]}/ cannot import $layer/"
            else -> null
        }
}

abstract class CheckUseCases : DefaultTask() {
    @get:InputFiles
    abstract val useCases: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val problems =
            useCases.files.sorted().mapNotNull { file ->
                problem(file)?.let { "${file.name}: $it. See docs/code-structure.md." }
            }
        if (problems.isNotEmpty()) throw GradleException(problems.joinToString("\n"))
    }

    /** ktlint keeps the indentation, so functions of the file and of its classes start at 0 or 4 spaces. */
    private fun problem(file: File): String? {
        val code = file.readLines()
        val offered =
            code.filter {
                Regex(
                    "^( {4})?([a-z@][^ (]* )*fun .*",
                ).matches(it) && !Regex(".*\\bprivate\\b.*\\bfun .*").matches(it)
            }
        return when {
            code.none { Regex("^class ${file.nameWithoutExtension}\\b.*").matches(it) } -> "it needs a class with the name of the file"
            offered.size != 1 -> "it offers ${offered.size} functions instead of one"
            !Regex(".*\\boperator fun invoke\\(.*").matches(offered.single()) -> "its function must be 'operator fun invoke'"
            else -> null
        }
    }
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
