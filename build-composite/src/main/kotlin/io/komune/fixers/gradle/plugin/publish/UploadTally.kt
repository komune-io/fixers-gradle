package io.komune.fixers.gradle.plugin.publish

import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging

/** What the concurrent uploads of one run gave, logged as each one ends. */
internal class UploadTally(private val totalFiles: Int) {
    private val completed = AtomicInteger(0)
    private val uploaded = AtomicInteger(0)
    private val uploadedMetadata = AtomicInteger(0)
    private val skipped = AtomicInteger(0)
    private val failed = AtomicInteger(0)
    private val notAttempted = AtomicInteger(0)
    private val errors = ConcurrentLinkedQueue<String>()

    val uploadedMetadataCount: Int get() = uploadedMetadata.get()
    val isClean: Boolean get() = failed.get() == 0 && notAttempted.get() == 0

    fun record(result: HttpPutResult, relativePath: String) {
        val progress = "${completed.incrementAndGet()}/$totalFiles"
        when (result) {
            HttpPutResult.Success -> {
                uploaded.incrementAndGet()
                if (File(relativePath).name.startsWith(MAVEN_METADATA)) uploadedMetadata.incrementAndGet()
                logger.lifecycle("  ✔ [$progress] Uploaded: $relativePath")
            }
            HttpPutResult.Conflict -> {
                skipped.incrementAndGet()
                logger.lifecycle("  ⚠ [$progress] Already exists, skipping: $relativePath")
            }
            is HttpPutResult.Error -> {
                failed.incrementAndGet()
                logger.lifecycle("  ✘ [$progress] Failed: $relativePath → ${result.describe()}")
                errors.add("$relativePath → ${result.describe()}: ${result.message}")
            }
        }
    }

    fun notAttempted(relativePath: String) {
        completed.incrementAndGet()
        notAttempted.incrementAndGet()
        logger.info("  ⏭ Not attempted: $relativePath")
    }

    fun summary() = MavenRepositoryUploader.UploadSummary(
        uploaded = uploaded.get(),
        skipped = skipped.get(),
        failed = failed.get(),
        errors = errors.toList(),
        notAttempted = notAttempted.get(),
    )

    private companion object {
        val logger: Logger = Logging.getLogger(UploadTally::class.java)
    }
}
