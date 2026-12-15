package io.komune.fixers.gradle.plugin.config

/** A package as a dependency asks for it: its name there, and its range, `npm:` alias included. */
internal data class Spec(val name: String, val range: String)
