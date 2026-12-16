package io.komune.fixers.gradle.plugin.kotlin

import java.io.File
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile

// `(?U)`: `\w` and `\b` read every Kotlin letter, not ASCII only.
private const val UNICODE = "(?U)"
private const val SPACE = """\s*"""
private val IMPORT_ALIAS = Regex("""$UNICODE\bimport\s+kotlin\s*\.\s*js\s*\.\s*JsExport\s+as\s+(\w+)""")
private val IMPORT_STAR = Regex("""$UNICODE\bimport\s+kotlin\s*\.\s*js\s*\.\s*JsExport\s*\.\s*\*""")

// The star import makes `Ignore` usable unqualified (`@Ignore`, `@[Ignore]`, `typealias Skip = Ignore`), which no
// name match tells apart from `kotlin.test.Ignore` or a class of the same name: the import itself is refused.
private const val STAR_IMPORT_FIX = "import of every member of JsExport: write JsExport.X qualified"

/**
 * The lines of a Kotlin source that use `@JsExport.Ignore` or could use it unqualified: the annotation qualified
 * (under a use-site target, across lines), its import, an alias of `JsExport` followed by `.Ignore`, and
 * `import kotlin.js.JsExport.*`, refused whatever follows it. Strings and comments are left out, their lines kept
 * so that the numbers hold. Names are matched, not resolved: a declaration of the user's own named `JsExport` with
 * an `Ignore` inside is refused too.
 */
internal fun jsExportIgnores(source: String): List<IndexedValue<String>> {
    val code = codeOnly(source)
    val names = listOf("JsExport") + IMPORT_ALIAS.findAll(code).map { it.groupValues[1] }
    val qualified = Regex("""$UNICODE\b(?:${names.joinToString("|")})$SPACE\.$SPACE""" + """Ignore\b""")
    val starImports = IMPORT_STAR.findAll(code).map { match -> code.lineOf(match.range.first) }.toSet()
    val lines = source.lines()
    return (qualified.findAll(code).map { match -> code.lineOf(match.range.first) } + starImports)
        .distinct()
        .sorted()
        .map { line ->
            val text = lines[line].trim()
            IndexedValue(line + 1, if (line in starImports) "$text ($STAR_IMPORT_FIX)" else text)
        }
        .toList()
}

private fun String.lineOf(offset: Int): Int = (0 until offset).count { this[it] == '\n' }

/**
 * Fails every Kotlin/JS compilation whose sources use `@JsExport.Ignore`. The annotation hides a member of an
 * exported declaration, so the JS surface becomes whatever the Kotlin API leaves once its non-JS members are
 * taken out: an interface with no callable member, a class with no constructor. The JS surface is written
 * instead, in `jsMain`, with JS types only, and the Kotlin API is not exported.
 *
 * `withType(Kotlin2JsCompile)` reaches `compileKotlinJs` and `compileTestKotlinJs`, and the four IR link tasks
 * (`compile{Development,Production}LibraryKotlinJs`, `compileTest{Development,Production}ExecutableKotlinJs`),
 * which run after a compile task has already read the same sources: only `.kt` files are read.
 */
internal fun Project.refuseJsExportIgnore() {
    tasks.withType(Kotlin2JsCompile::class.java).configureEach {
        val kotlinSources = sources
        val task = path
        doFirst {
            val found = kotlinSources.files.filter { file -> file.extension == "kt" }.sorted()
                .flatMap(File::jsExportIgnoreLines)
            if (found.isNotEmpty()) {
                throw GradleException(
                    "$task: @JsExport.Ignore leaves JS a Kotlin API with its members taken out. Write the JS form " +
                        "in jsMain, a declaration exported in its place that takes and returns JS values only " +
                        "(Promise, arrays, JSON), and stop exporting the Kotlin one; or stop exporting the " +
                        "declaration. The annotation is found by name, outside strings and comments; an alias of it " +
                        "declared in a dependency is not seen:\n" + found.joinToString("\n")
                )
            }
        }
    }
}

private fun File.jsExportIgnoreLines(): List<String> =
    jsExportIgnores(readText()).map { (line, text) -> "$path:$line: $text" }
