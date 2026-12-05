plugins {
    id("tieba-android-library")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    buildFeatures {
        compose = true
    }

    composeCompiler {
        stabilityConfigurationFiles.set(
            listOf(rootProject.layout.projectDirectory.file("compose_stability_configuration.txt"))
        )
    }
}
