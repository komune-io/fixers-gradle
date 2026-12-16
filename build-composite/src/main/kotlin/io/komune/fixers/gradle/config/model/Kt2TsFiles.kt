package io.komune.fixers.gradle.config.model

/** What `tsGen` writes to the output directory, which the project commits. */
enum class Kt2TsFiles {
    /** Every file of the Kotlin/JS packages: for a front that imports the copy, `.mjs` included. */
    ALL,

    /**
     * The declarations (`.d.mts`) and the `package.json` of each package only: the TypeScript
     * contract a library commits to review it.
     */
    DECLARATIONS;

    companion object {
        /** The version of every `package.json` `tsGen` writes, so that a release rewrites none of them. */
        const val CONTRACT_VERSION = "0.0.0"
    }
}
