package io.komune.fixers.gradle.plugin.npm.task

import io.komune.fixers.gradle.buildFixersRoot
import java.io.File
import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Unit tests for NpmTsGenTask.
 */
class NpmTsGenTaskTest {

    @TempDir
    lateinit var buildDir: File

    @Test
    fun `should clean files in build directory using configured regexes`() {
        val file = File(buildDir, "api.d.ts")
        file.writeText("value: kotlin.Long;")
        val project = ProjectBuilder.builder().buildFixersRoot()
        val task = project.tasks.register("npmTsGen", NpmTsGenTask::class.java).get()
        task.packageDir = buildDir.absolutePath
        task.cleaning = mapOf(".d.ts" to listOf(Regex("""kotlin\.Long""") to "number"))

        task.doAction()

        assertThat(file.readText()).isEqualTo("value: number;")
    }

    @Test
    fun `should drop the types entry of a package that emits no declarations`() {
        val packageJson = File(buildDir, "package.json")
        packageJson.writeText(
            "{\n  \"name\": \"empty\",\n  \"types\": \"kotlin/empty.d.mts\",\n  \"version\": \"1.0.0\"\n}\n"
        )
        val project = ProjectBuilder.builder().buildFixersRoot()
        val task = project.tasks.register("npmTsGen", NpmTsGenTask::class.java).get()
        task.packageDir = buildDir.absolutePath

        task.doAction()

        assertThat(packageJson.readText()).isEqualTo("{\n  \"name\": \"empty\",\n  \"version\": \"1.0.0\"\n}\n")
    }

    @Test
    fun `should keep the types entry of a package that emits its declarations`() {
        File(buildDir, "kotlin").mkdirs()
        File(buildDir, "kotlin/pkg.d.mts").writeText("export declare const answer: number;\n")
        val packageJson = File(buildDir, "package.json")
        val content = "{\n  \"name\": \"pkg\",\n  \"types\": \"kotlin/pkg.d.mts\",\n  \"version\": \"1.0.0\"\n}\n"
        packageJson.writeText(content)
        val project = ProjectBuilder.builder().buildFixersRoot()
        val task = project.tasks.register("npmTsGen", NpmTsGenTask::class.java).get()
        task.packageDir = buildDir.absolutePath

        task.doAction()

        assertThat(packageJson.readText()).isEqualTo(content)
    }

    @Test
    fun `should be a no-op with empty cleaning configuration`() {
        val file = File(buildDir, "api.d.ts")
        file.writeText("value: kotlin.Long;")
        val project = ProjectBuilder.builder().buildFixersRoot()
        val task = project.tasks.register("npmTsGen", NpmTsGenTask::class.java).get()
        task.packageDir = buildDir.absolutePath

        task.doAction()

        assertThat(file.readText()).isEqualTo("value: kotlin.Long;")
    }
}
