package io.komune.gradle.sandbox.domain.family

import kotlin.js.JsExport

/** One page of items: a generic class whose type argument is a Kotlin type. */
@JsExport
data class Page<T>(val total: Int, val items: List<T>)
