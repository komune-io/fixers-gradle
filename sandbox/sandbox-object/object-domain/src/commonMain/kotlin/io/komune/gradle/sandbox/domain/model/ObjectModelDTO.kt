package io.komune.gradle.sandbox.domain.model

import kotlin.js.JsExport

@JsExport
interface ObjectModelDTO {
    val id: ObjectId
    val name: ObjectName
}
