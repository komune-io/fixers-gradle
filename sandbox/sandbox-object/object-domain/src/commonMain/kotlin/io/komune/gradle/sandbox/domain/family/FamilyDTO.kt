package io.komune.gradle.sandbox.domain.family

import kotlin.js.JsExport
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@JsExport
@OptIn(ExperimentalTime::class)
interface FamilyDTO {
    val tags: List<String>
    val owners: Set<String>
    val counts: Map<String, List<Long>>
    val byShape: Map<Shape, Int>
    val total: Long
    val shape: Shape
    val level: Level

    // What the export cannot express reaches the declarations only where a build allows it.
    @Suppress("NON_EXPORTABLE_TYPE")
    val createdAt: Instant
    val note: String?
}
