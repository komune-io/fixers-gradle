package io.komune.fixers.gradle.plugin.kotlin

internal sealed interface Mode {
    data class Code(val depth: Int) : Mode
    data class Block(val depth: Int) : Mode
    data class Text(val dollars: Int, val isRaw: Boolean) : Mode
}
