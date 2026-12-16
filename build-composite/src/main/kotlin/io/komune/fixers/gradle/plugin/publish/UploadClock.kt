package io.komune.fixers.gradle.plugin.publish

import kotlinx.coroutines.delay

/** Time as the uploader sees it, so that tests can pause for minutes without waiting. */
internal interface UploadClock {
    fun nowMillis(): Long
    suspend fun sleep(millis: Long)

    /** Waits until [epochMillis]; how uploads are spaced from one another. */
    suspend fun sleepUntil(epochMillis: Long) {
        val millis = epochMillis - nowMillis()
        if (millis > 0) sleep(millis)
    }

    /** The pause every upload waits on after a transient failure. */
    suspend fun pause(millis: Long) = sleep(millis)

    companion object {
        val SYSTEM: UploadClock = object : UploadClock {
            override fun nowMillis(): Long = System.currentTimeMillis()
            override suspend fun sleep(millis: Long) = delay(millis)
        }
    }
}
