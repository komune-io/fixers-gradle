plugins {
    `kotlin-dsl`
    jacoco
}

repositories {
    mavenCentral()
    gradlePluginPortal()
}

val generateToolVersions = tasks.register("generateToolVersions") {
    val jacocoVersion = libs.versions.jacoco.get()
    val bouncyCastleVersion = libs.versions.bouncycastle.get()
    val npmWsVersion = libs.versions.npm.ws.get()
    val npmAjvVersion = libs.versions.npm.ajv.get()
    val npmMochaGlobVersion = libs.versions.npm.mocha.glob.get()
    val npmMochaMinimatchVersion = libs.versions.npm.mocha.minimatch.get()
    val npmMochaDiffVersion = libs.versions.npm.mocha.diff.get()
    val npmMochaSerializeJavascriptVersion = libs.versions.npm.mocha.serialize.javascript.get()
    val outputDir = layout.buildDirectory.dir("generated/fixers/kotlin")
    inputs.property("jacocoVersion", jacocoVersion)
    inputs.property("bouncyCastleVersion", bouncyCastleVersion)
    inputs.property("npmWsVersion", npmWsVersion)
    inputs.property("npmAjvVersion", npmAjvVersion)
    inputs.property("npmMochaGlobVersion", npmMochaGlobVersion)
    inputs.property("npmMochaMinimatchVersion", npmMochaMinimatchVersion)
    inputs.property("npmMochaDiffVersion", npmMochaDiffVersion)
    inputs.property("npmMochaSerializeJavascriptVersion", npmMochaSerializeJavascriptVersion)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("io/komune/fixers/gradle/config/model/FixersToolVersions.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package io.komune.fixers.gradle.config.model
            |
            |/**
            | * Tool versions generated from gradle/libs.versions.toml.
            | */
            |object FixersToolVersions {
            |    const val jacoco = "$jacocoVersion"
            |    const val bouncyCastle = "$bouncyCastleVersion"
            |    const val npmWs = "$npmWsVersion"
            |    const val npmAjv = "$npmAjvVersion"
            |    const val npmMochaGlob = "$npmMochaGlobVersion"
            |    const val npmMochaMinimatch = "$npmMochaMinimatchVersion"
            |    const val npmMochaDiff = "$npmMochaDiffVersion"
            |    const val npmMochaSerializeJavascript = "$npmMochaSerializeJavascriptVersion"
            |}
            |""".trimMargin()
        )
    }
}

apply(from = "boot-images/generate-boot-images.gradle.kts")

kotlin.sourceSets.named("main") {
    kotlin.srcDir(generateToolVersions)
    kotlin.srcDir(tasks.named("generateBootImages"))
}

dependencies {
    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))

    implementation(kotlin("gradle-plugin", embeddedKotlinVersion))

    implementation(libs.detektGradlePlugin)
    implementation(libs.npmPublishGradlePlugin)
    implementation(libs.sonarqubeGradlePlugin)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(gradleTestKit())
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.assertj.core)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    // Unit tests must be deterministic regardless of ambient release credentials:
    // FIXERS_* env vars are read as property conventions by the config models, and VERSION
    // (exported by CI) wins over the VERSION file the tests write.
    setEnvironment(environment.filterKeys { !it.startsWith("FIXERS_") && it != "VERSION" })
    // Controlled env values for PropertyUtils env-priority tests
    environment("PROPERTY_UTILS_TEST_STRING", "env-value")
    environment("PROPERTY_UTILS_TEST_INT", "42")
    environment("PROPERTY_UTILS_TEST_BOOL", "true")
    testLogging {
        events("passed", "skipped", "failed")
    }
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}
