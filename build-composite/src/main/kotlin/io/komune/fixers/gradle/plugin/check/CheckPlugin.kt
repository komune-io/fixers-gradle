package io.komune.fixers.gradle.plugin.check

import io.komune.fixers.gradle.config.fixers
import org.gradle.api.Plugin
import org.gradle.api.Project

class CheckPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.gradle.projectsEvaluated {
            val config = target.rootProject.extensions.fixers

            // Use SonarQubeConfigurator for SonarQube setup
            val sonarConfigurator = SonarQubeConfigurator(target)
            sonarConfigurator.configure(config?.sonar, config?.bundle)

            target.configureDetekt()

            // Configure JaCoCo for subprojects
            target.subprojects {
                val jacocoConfigurator = JacocoConfigurator(this)
                jacocoConfigurator.configure(config?.jacoco)
            }
        }
    }
}
