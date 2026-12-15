package io.komune.gradle.sandbox.domain.family

import kotlin.js.JsExport

@JsExport
enum class Level(val weight: Int) {
    LOW(weight = 1),
    HIGH(weight = 2);

    fun heavierThan(other: Level): Boolean = weight > other.weight
}
