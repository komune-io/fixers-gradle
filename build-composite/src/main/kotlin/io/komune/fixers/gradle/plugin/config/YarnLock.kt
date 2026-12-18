package io.komune.fixers.gradle.plugin.config

// A yarn v1 lock as checkYarnResolutions reads it.

private const val NPM_ALIAS = "npm:"

// The package installed: the alias target for `npm:other@range`, else [Spec.name].
private val Spec.target: String
    get() = if (range.startsWith(NPM_ALIAS)) spec(range.removePrefix(NPM_ALIAS)).name else name

internal fun Spec.isOf(pkg: String) = name == pkg || target == pkg

/** One block of the lock: every spec its header lists, the version they resolve to, its dependencies. */
internal class LockEntry(val specs: Set<Spec>, val version: String?, val dependencies: Set<Spec>) {
    fun isOf(pkg: String) = specs.any { it.isOf(pkg) }
}

// Splits `a/@scope/b/c` into `[a, @scope/b, c]`.
internal fun packageNames(path: String): List<String> {
    val names = mutableListOf<String>()
    val segments = path.split("/").iterator()
    while (segments.hasNext()) {
        val segment = segments.next()
        names += if (segment.startsWith("@") && segments.hasNext()) "$segment/${segments.next()}" else segment
    }
    return names
}

internal fun parseYarnLock(lock: String): List<LockEntry> {
    val entries = mutableListOf<LockEntry>()
    var specs = emptySet<Spec>()
    var version: String? = null
    val dependencies = mutableSetOf<Spec>()
    var isInDependencies = false
    fun flush() {
        if (specs.isNotEmpty()) entries += LockEntry(specs, version, dependencies.toSet())
    }
    lock.lineSequence().forEach { line ->
        when {
            line.isBlank() || line.startsWith("#") -> {
                // Blank lines and comments carry nothing.
            }
            !line.startsWith(" ") -> {
                flush()
                specs = line.trim().removeSuffix(":").split(",").mapTo(mutableSetOf()) { spec(it.trim()) }
                version = null
                dependencies.clear()
                isInDependencies = false
            }
            line.startsWith("    ") && isInDependencies -> {
                val field = line.trim()
                dependencies += Spec(
                    name = field.substringBefore(" ").trim('"'),
                    range = field.substringAfter(" ").trim('"'),
                )
            }
            else -> {
                val field = line.trim()
                isInDependencies = field == "dependencies:" || field == "optionalDependencies:"
                if (field.startsWith("version ")) version = field.removePrefix("version ").trim('"')
            }
        }
    }
    flush()
    return entries
}

// `"@scope/name@^1.0.0"` or `name@1.0.0` to its package name and range.
private fun spec(spec: String): Spec {
    val unquoted = spec.trim('"')
    val at = unquoted.indexOf('@', startIndex = 1)
    return if (at < 0) {
        Spec(name = unquoted, range = "")
    } else {
        Spec(name = unquoted.substring(startIndex = 0, endIndex = at), range = unquoted.substring(startIndex = at + 1))
    }
}
