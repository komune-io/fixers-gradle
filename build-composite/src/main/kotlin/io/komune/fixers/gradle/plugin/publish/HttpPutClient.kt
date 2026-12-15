package io.komune.fixers.gradle.plugin.publish

import java.io.File

fun interface HttpPutClient {
    fun put(url: String, authHeader: String, file: File): HttpPutResult
}
