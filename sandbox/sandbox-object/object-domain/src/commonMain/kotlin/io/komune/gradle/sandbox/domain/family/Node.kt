package io.komune.gradle.sandbox.domain.family

import kotlin.js.JsExport

/** A tree: a type that holds itself. */
@JsExport
interface Node {
    val name: String
    val children: List<Node>
}
