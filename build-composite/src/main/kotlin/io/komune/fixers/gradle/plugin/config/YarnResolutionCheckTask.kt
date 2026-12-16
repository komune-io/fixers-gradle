package io.komune.fixers.gradle.plugin.config

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Fails when a yarn resolution forced on the Kotlin/JS lock is not scoped to any depth (`**`
 * then `/`), or has no effect on `kotlin-js-store/yarn.lock`. Yarn ignores a path it cannot
 * match without a word, and a pin whose parent left the tree keeps a dead entry in the lock, so
 * neither shows up otherwise.
 */
@DisableCachingByDefault(because = "A verification that produces no output")
abstract class YarnResolutionCheckTask : DefaultTask() {

    /** Resolution path to the versions it forces, as declared with `resolution(path, version)`. */
    @get:Input
    abstract val resolutions: MapProperty<String, List<String>>

    /** The resolutions of [FIXERS_YARN_PINS], path to forced version. */
    @get:Input
    abstract val fixersPins: MapProperty<String, String>

    /** The lock, which may be missing: a missing lock is a failure of this check, not of Gradle's. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val lockFile: ConfigurableFileCollection

    /**
     * The root `package.json` that `rootPackageJson` writes, whose `workspaces` are the Kotlin/JS
     * modules: yarn keeps them out of the lock, so their dependencies are read from their own
     * `package.json`.
     */
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val rootPackageJson: RegularFileProperty

    @TaskAction
    fun check() {
        val lock = lockFile.files.firstOrNull { it.exists() }?.readText()
        val root = rootPackageJson.orNull?.asFile
        val problems = yarnResolutionProblems(
            resolutions = resolutions.get(),
            lock = lock,
            workspaces = root?.let(::workspaceDependencies).orEmpty(),
            fixersPins = fixersPins.get(),
        )
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Yarn resolutions without effect on the Kotlin/JS lock:\n" +
                    problems.joinToString("\n") { "  - $it" }
            )
        }
    }
}
