package io.komune.fixers.gradle.plugin.config

import io.komune.fixers.gradle.config.ConfigExtension
import io.komune.fixers.gradle.config.model.Kt2Ts
import io.komune.fixers.gradle.config.model.Kt2TsFiles
import java.io.File
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.PathSensitivity
import org.gradle.kotlin.dsl.invoke
import org.gradle.kotlin.dsl.register

/**
 * Registers on the root project `tsGen`, which writes the TypeScript contract of the build from its
 * Kotlin/JS output, `cleanTsGen`, and `checkTsGen` (see [registerTsGenCheck]).
 */
internal fun Project.configureKt2Ts(mainConfig: ConfigExtension?) {
    val target = rootProject
    val config = mainConfig?.kt2Ts ?: return
    // Kotlin/JS writes build/js/packages while it assembles a library distribution.
    val jsDistributions = target.allprojects.map { project ->
        project.tasks.named { it.endsWith(JS_DISTRIBUTION_SUFFIX) }
    }
    // Resolved when a task is realized, not when the plugin is applied.
    val source by lazy {
        val buildDirectory = target.layout.buildDirectory.asFile.get()
        target.file(config.inputDirectory.orNull ?: "${buildDirectory.absolutePath}/js/packages/")
    }
    val output by lazy { target.file(config.outputDirectory.get()) }
    val cleaning by lazy { config.buildCleaningRegex() }
    target.tasks {
        register<Delete>("cleanTsGen") {
            mustRunAfter(jsDistributions)
            delete(config.outputDirectory.get())
        }

        // Not a Copy or a Sync: either tracks its whole destination, and with it the links a JS package
        // manager makes under node_modules — a dangling one fails the task, each install makes it stale.
        register("tsGen") {
            dependsOn(jsDistributions)
            mustRunAfter("cleanTsGen")
            val from = source
            val into = output
            val rules = cleaning
            val committed = config.committedFiles
            val additional = config.additionalCleaning
            inputs.files(target.emittedTree(from)).withPathSensitivity(PathSensitivity.RELATIVE).skipWhenEmpty()
            inputs.property("cleaning", rules.fingerprint())
            inputs.property("committedFiles", committed)
            outputs.files(target.packageTree(into))
            doLast {
                into.writeContract(
                    source = from,
                    rules = rules,
                    committed = committed.get(),
                    additional = additional.get(),
                )
            }
        }
    }
    target.registerTsGenCheck(config, jsDistributions) { Triple(first = source, second = output, third = cleaning) }
}

// Whether this mode writes the file at [path], relative to the packages directory.
private fun Kt2TsFiles.writes(path: String): Boolean = when (this) {
    Kt2TsFiles.ALL -> true
    Kt2TsFiles.DECLARATIONS ->
        path.endsWith(DMTS) || path.substringAfterLast('/') == PACKAGE_JSON
}

/**
 * Makes this directory the contract `tsGen` writes from the Kotlin/JS output under [source]: the
 * files [committed] keeps, cleaned by [rules], each `package.json` at [Kt2TsFiles.CONTRACT_VERSION],
 * without its `main` entry under [Kt2TsFiles.DECLARATIONS]: they ship no module for it to name, and
 * without a `types` entry that names no file of its package: since 2.5, Kotlin/JS writes no
 * declarations for a module that exports nothing, but still names them.
 * Fails when one of the [additional] rules, the build's own, changes no file of the contract.
 */
internal fun File.writeContract(
    source: File,
    rules: Map<String, List<Pair<Regex, String>>>,
    committed: Kt2TsFiles,
    additional: Map<String, List<Pair<Regex, String>>> = emptyMap(),
) {
    syncFrom(source) { committed.writes(it) }
    val applied = cleanTree(rules)
    val dead = additional.flatMap { (suffix, changes) ->
        changes.filter { (old, new) -> CleaningRule(suffix, old, new) !in applied }
            .map { (old, _) -> "$suffix: $old" }
    }
    if (dead.isNotEmpty()) {
        throw GradleException(
            "kt2Ts additionalCleaning rules matched no file of the contract:\n" + dead.joinToString("\n") +
                "\nThe declarations keep the Kotlin types since fixers 0.47.0 (KtList, KtMap, bigint, enum " +
                "classes), so a rule written against the former output (`[]`, `Record<`, `number`) no longer " +
                "applies: delete it, or rewrite it against the declarations tsGen writes now."
        )
    }
    packageFiles().filterKeys { it.substringAfterLast('/') == PACKAGE_JSON }.values.forEach { file ->
        val versioned = packageVersion.replace(
            input = file.readText(),
            replacement = """  "version": "${Kt2TsFiles.CONTRACT_VERSION}"""",
        )
        val written = if (committed == Kt2TsFiles.DECLARATIONS) {
            packageMain.replace(input = versioned, replacement = "")
        } else {
            versioned
        }
        file.writeText(written.withoutMissingTypes(file.parentFile))
    }
}

private val packageMain = Regex("""^  "main": "[^"]*",\n""", RegexOption.MULTILINE)
private val packageTypes = Regex("""^  "types": "([^"]*)",\n""", RegexOption.MULTILINE)

// This `package.json` without its `types` entry when [packageDir] holds no such file.
private fun String.withoutMissingTypes(packageDir: File): String =
    packageTypes.replace(this) { types ->
        if (packageDir.resolve(types.groupValues[1]).isFile) types.value else ""
    }

// Each NPM package is cleaned alone, so a rule may rightly change none of one package's files;
// `tsGen` and `checkTsGen`, which see every package, refuse a rule that changes nothing.
// Its `package.json` loses a `types` entry that names no file of the package, as `tsGen` does.
fun cleanProjectDir(folder: String, cleaning: Map<String, List<Pair<Regex, String>>>) {
    val packageDir = File(folder)
    packageDir.listFiles()?.forEach { file ->
        file.cleanFile(cleaning)
    }
    packageDir.resolve(PACKAGE_JSON).dropMissingTypes()
}

// Rewrites this `package.json`, when there is one, without a `types` entry its package lacks.
private fun File.dropMissingTypes() {
    if (!isFile) return
    val content = readText()
    val written = content.withoutMissingTypes(parentFile)
    if (written != content) {
        writeText(written)
    }
}

fun Kt2Ts.buildCleaningRegex(): Map<String, List<Pair<Regex, String>>> {
    val additionalCleaningMap = additionalCleaning.get()
    val cleaning = mutableMapOf(
        // The ES module exporter writes `.d.mts`; fixers compiles no other JS module kind.
        DMTS to dmtsCleaning()
            + additionalCleaningMap[DMTS].orEmpty(),
        PACKAGE_JSON to listOf(
            Regex("""("devDependencies": \{)(.|\n)*?(},)""") to "$1$3"
        ) + pinnedDependencyCleaning() + additionalCleaningMap[PACKAGE_JSON].orEmpty()
    )

    // Add any additional cleaning patterns not already included
    additionalCleaningMap.filterKeys { it !in cleaning.keys }.forEach { (key, value) ->
        cleaning[key] = value
    }

    return cleaning
}

// A rule by value: the configuration cache hands a task its own copies of the regexes.
internal data class CleaningRule(
    val suffix: String,
    val pattern: String,
    val options: Set<RegexOption>,
    val replacement: String,
) {
    constructor(suffix: String, regex: Regex, replacement: String) :
        this(suffix = suffix, pattern = regex.pattern, options = regex.options, replacement = replacement)
}

/** Cleans every file of this tree with [cleaning], and answers the rules that changed one. */
internal fun File.cleanTree(cleaning: Map<String, List<Pair<Regex, String>>>): Set<CleaningRule> =
    walkTopDown().onEnter { it.name != NODE_MODULES }.filter { it.isFile }
        .flatMap { it.cleanFile(cleaning) }
        .toSet()

private fun File.cleanFile(cleaning: Map<String, List<Pair<Regex, String>>>): Set<CleaningRule> =
    cleaning.filterKeys { suffix -> name.endsWith(suffix) }
        .flatMap { (suffix, changes) -> cleanFile(suffix, changes) }
        .toSet()

// Cleans this file with the [changes] of its [suffix], and answers those that matched it.
private fun File.cleanFile(suffix: String, changes: List<Pair<Regex, String>>): List<CleaningRule> {
    val content = readText()
    val applied = mutableListOf<CleaningRule>()
    val cleaned = changes.fold(content) { acc, (old, new) ->
        if (old.containsMatchIn(acc)) applied += CleaningRule(suffix, old, new)
        acc.replace(old, new)
    }
    val newContent = if (suffix == DMTS) finishDeclarations(cleaned) else cleaned
    if (newContent != content) {
        writeText(newContent)
    }
    return applied
}

private const val DMTS = ".d.mts"

internal const val PACKAGE_JSON = "package.json"
