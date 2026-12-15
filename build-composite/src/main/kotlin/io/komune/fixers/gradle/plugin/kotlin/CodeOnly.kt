package io.komune.fixers.gradle.plugin.kotlin

/**
 * [source] with every string, character literal and comment blanked, newlines kept: what is left is code. Knows
 * `"…"` with escapes, raw `"""…"""`, templates `${…}` holding code (strings and braces included), multi-dollar
 * strings (`$$"…"`, whose templates are `$${…}`), `'…'`, names between backticks, and nested `/* /* */ */`
 * comments. A name between backticks is kept as one identifier, each character no identifier holds read as `_`.
 */
internal fun codeOnly(source: String): String = CodeOnly(source).run()

private const val TRIPLE_QUOTE = "\"\"\""

private class CodeOnly(private val source: String) {
    private val out = StringBuilder(source.length)

    // The modes left to return to: the code around a string or a comment, the string around a template.
    private val stack = ArrayDeque<Mode>()
    private var mode: Mode = Mode.Code(0)
    private var i = 0

    fun run(): String {
        while (i < source.length) {
            when (val current = mode) {
                is Mode.Code -> if (!opensNonCode(current)) braceOrKeep(current)
                is Mode.Block -> block(current)
                is Mode.Text -> text(current)
            }
        }
        return out.toString()
    }

    private fun startsWith(text: String) = source.startsWith(text, i)

    // A comment, a string, a character literal or a backticked name starting here, entered and blanked.
    private fun opensNonCode(current: Mode.Code): Boolean {
        // `$$"…"` interpolates `$${…}` only: the dollars before a string's opening quote.
        val dollars = maxOf(a = 1, b = (i - 1 downTo 0).takeWhile { at -> source[at] == '$' }.count())
        when {
            startsWith("//") -> blank(source.indexOf('\n', i).let { end -> if (end < 0) source.length else end } - i)
            startsWith("/*") -> enter(Mode.Block(1), current, length = 2)
            startsWith(TRIPLE_QUOTE) -> enter(Mode.Text(dollars, isRaw = true), current, TRIPLE_QUOTE.length)
            startsWith("\"") -> enter(Mode.Text(dollars, isRaw = false), current, length = 1)
            startsWith("'") -> blank(charLiteralLength(source, i))
            startsWith("`") -> backticked()
            else -> return false
        }
        return true
    }

    private fun braceOrKeep(current: Mode.Code) {
        val isInTemplate = stack.lastOrNull() is Mode.Text
        when {
            startsWith("{") -> {
                mode = Mode.Code(current.depth + 1)
                keep()
            }
            startsWith("}") && current.depth == 0 && isInTemplate -> {
                leave(1)
            }
            startsWith("}") -> {
                mode = Mode.Code(maxOf(a = 0, b = current.depth - 1))
                keep()
            }
            else -> {
                keep()
            }
        }
    }

    private fun block(current: Mode.Block) {
        when {
            startsWith("/*") -> {
                mode = Mode.Block(current.depth + 1)
                blank(2)
            }
            startsWith("*/") && current.depth == 1 -> {
                leave(2)
            }
            startsWith("*/") -> {
                mode = Mode.Block(current.depth - 1)
                blank(2)
            }
            else -> {
                blank(1)
            }
        }
    }

    private fun text(current: Mode.Text) {
        val template = "$".repeat(current.dollars) + "{"
        when {
            current.isRaw && startsWith(TRIPLE_QUOTE) ->
                leave(generateSequence(TRIPLE_QUOTE.length) { it + 1 }.first { source.getOrNull(i + it) != '"' })
            !current.isRaw && startsWith("\\") -> blank(minOf(a = 2, b = source.length - i))
            !current.isRaw && startsWith("\"") -> leave(1)
            startsWith(template) -> enter(Mode.Code(0), current, length = template.length)
            else -> blank(1)
        }
    }

    // A name between backticks: `JsExport` names the annotation, `Ex port` an alias of it. Read as one identifier,
    // each character outside one as `_`: its quotes open no string, its dots and spaces spell no `JsExport.Ignore`.
    private fun backticked() {
        val end = (i + 1 until source.length).firstOrNull { at -> source[at] == '`' || source[at] == '\n' }
            ?: source.length
        blank(1)
        while (i < end) {
            out.append(source[i].takeIf { it.isLetterOrDigit() || it == '_' } ?: '_')
            i++
        }
        if (source.getOrNull(i) == '`') blank(1)
    }

    private fun enter(inner: Mode, outer: Mode, length: Int) {
        stack.addLast(outer)
        mode = inner
        blank(length)
    }

    private fun leave(length: Int) {
        mode = stack.removeLast()
        blank(length)
    }

    private fun keep() {
        out.append(source[i])
        i++
    }

    private fun blank(length: Int) {
        repeat(length) { k -> out.append(if (source[i + k] == '\n') '\n' else ' ') }
        i += length
    }
}

private fun charLiteralLength(source: String, start: Int): Int {
    var end = start + 1
    while (end < source.length && source[end] != '\'' && source[end] != '\n') {
        end += if (source[end] == '\\') 2 else 1
    }
    return minOf(a = end + 1, b = source.length) - start
}
