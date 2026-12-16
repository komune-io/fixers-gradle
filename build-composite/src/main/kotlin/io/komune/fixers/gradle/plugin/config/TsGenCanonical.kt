package io.komune.fixers.gradle.plugin.config

// The canonical forms `checkTsGen` compares a generated file and its committed copy by, so that a
// reorder the emitter makes between two compilations of one source is not a change.

private val metadataInterfaces = Regex("""\[([A-Za-z_$][A-Za-z0-9_$]*(?:, [A-Za-z_$][A-Za-z0-9_$]*)+)\]""")
private val reorderedRegions = setOf("//region block: pre-declaration", "//region block: post-declaration")

/**
 * The Kotlin/JS emitter (2.4) reorders the top-level declarations and the interface lists of
 * `initMetadataFor*` between two compilations of one source. The canonical form sorts both,
 * outside the regions and in the pre- and post-declaration ones; elsewhere a reorder is a change.
 */
internal fun canonicalMjs(text: String): String {
    data class Block(val isSorted: Boolean) {
        val declarations = mutableListOf<StringBuilder>()
    }
    val blocks = mutableListOf(Block(isSorted = true))
    text.lineSequence().forEach { line ->
        val declarations = blocks.last().declarations
        when {
            line.startsWith("//region") -> {
                blocks.add(Block(isSorted = false).apply { declarations.add(StringBuilder(line)) })
                blocks.add(Block(isSorted = line in reorderedRegions))
            }
            line.startsWith("//endregion") -> {
                blocks.add(Block(isSorted = false).apply { declarations.add(StringBuilder(line)) })
                blocks.add(Block(isSorted = true))
            }
            declarations.isEmpty() || line.isNotEmpty() && !line[0].isWhitespace() && line[0] !in "})]" -> {
                declarations.add(StringBuilder(line))
            }
            else -> {
                declarations.last().append('\n').append(line)
            }
        }
    }
    return blocks.joinToString("\n") { block ->
        val declarations = block.declarations.map { it.toString() }
        if (!block.isSorted) {
            declarations.joinToString("\n")
        } else {
            declarations.map { declaration ->
                if (!declaration.startsWith("initMetadataFor")) {
                    declaration
                } else {
                    metadataInterfaces.replace(declaration) { match ->
                        "[" + match.groupValues[1].split(", ").sorted().joinToString(", ") + "]"
                    }
                }
            }.sorted().joinToString("\n")
        }
    }
}

private fun String.isComment(): Boolean = startsWith("//") || startsWith("/*")

/**
 * The Kotlin/JS emitter (2.4) writes the top-level declarations of a `.d.mts` in an order that
 * varies between two compilations of one source: it follows the order the source files reach the
 * compiler, which two CI runners need not share. The canonical form sorts them, each with the
 * comments written above it and the lines of its body: a declaration starts at a line that begins
 * at column 0 and does not close a block, and a blank line is one of its own. Inside a declaration,
 * a class's members or a namespace's, nothing is sorted: they come from one source file, in its order.
 */
internal fun canonicalDmts(text: String): String {
    val declarations = mutableListOf<StringBuilder>()
    var commentOnly = false
    text.lineSequence().forEach { line ->
        val atColumnZero = line.isNotEmpty() && !line[0].isWhitespace() && line[0] !in "})]"
        val startsDeclaration = line.isEmpty() || atColumnZero && !commentOnly
        if (declarations.isEmpty() || startsDeclaration) {
            declarations.add(StringBuilder(line))
            commentOnly = line.isComment()
        } else {
            declarations.last().append('\n').append(line)
            if (atColumnZero && !line.isComment()) commentOnly = false
        }
    }
    return declarations.map { it.toString() }.sorted().joinToString("\n")
}
