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
 * comments written above it and the lines of its body. A declaration starts at a line that begins
 * at column 0, outside any comment, bracket or template literal, and does not close a block; a
 * blank line there is one of its own. Inside a declaration, a class's members or a namespace's,
 * nothing is sorted: they come from one source file, in its order.
 */
internal fun canonicalDmts(text: String): String {
    val declarations = mutableListOf<StringBuilder>()
    val nesting = DmtsNesting()
    var commentOnly = false
    text.lineSequence().forEach { line ->
        val atTopLevel = nesting.isTopLevel
        val atColumnZero = line.isNotEmpty() && !line[0].isWhitespace() && line[0] !in "})]"
        val startsDeclaration = atTopLevel && (line.isEmpty() || atColumnZero && !commentOnly)
        if (declarations.isEmpty() || startsDeclaration) {
            declarations.add(StringBuilder(line))
            commentOnly = line.isComment()
        } else {
            declarations.last().append('\n').append(line)
            if (atTopLevel && atColumnZero && !line.isComment()) commentOnly = false
        }
        nesting.read(line)
    }
    return declarations.map { it.toString() }.sorted().joinToString("\n")
}

/**
 * Where a `.d.mts` stands between two lines: inside a block comment, a template literal type, or
 * brackets, which a line comment or a string literal type does not open or close.
 */
private class DmtsNesting {
    private var depth = 0
    private var inComment = false
    private var inTemplate = false

    val isTopLevel: Boolean get() = depth == 0 && !inComment && !inTemplate

    fun read(line: String) {
        var index = 0
        while (index < line.length) index = next(line, index)
    }

    // The index after the token that starts at [index].
    private fun next(line: String, index: Int): Int = when {
        inComment -> endOf(line.indexOf("*/", index), 2) { inComment = false } ?: line.length
        inTemplate -> endOf(line.closingQuote(index, '`'), 1) { inTemplate = false } ?: line.length
        else -> nextOutsideLiterals(line, index)
    }

    // The index after the token that starts at [index], outside a block comment and a template literal.
    private fun nextOutsideLiterals(line: String, index: Int): Int = when {
        line.startsWith("//", index) -> line.length
        line.startsWith("/*", index) -> (index + 2).also { inComment = true }
        line[index] == '`' -> (index + 1).also { inTemplate = true }
        line[index] in "\"'" -> endOf(line.closingQuote(index + 1, line[index]), 1) {} ?: line.length
        line[index] in "{[(" -> (index + 1).also { depth++ }
        line[index] in "}])" -> (index + 1).also { depth = maxOf(0, depth - 1) }
        else -> index + 1
    }

    // Past a closing token of [length] found at [found], having run [close]; null when none was found.
    private inline fun endOf(found: Int, length: Int, close: () -> Unit): Int? =
        if (found < 0) null else (found + length).also { close() }

    // The index of the first unescaped [quote] at or after [from], or -1.
    private fun String.closingQuote(from: Int, quote: Char): Int {
        var index = from
        while (index < length) {
            when (this[index]) {
                quote -> return index
                '\\' -> index += 2
                else -> index++
            }
        }
        return -1
    }
}
