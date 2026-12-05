plugins {
    alias(libs.plugins.tieba.android.compose.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.ksp)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.misc"
}

dependencies {
    implementation(project(":core-ui"))
    implementation(project(":core-api"))
    implementation(project(":core-data"))
    implementation(libs.kotlin.reflect)
    implementation(libs.zoomimage.compose.sketch)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.animation)
    implementation(libs.compose.material)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui)
    implementation(libs.airbnb.lottie.compose)
    implementation(libs.androidx.constraintlayout.compose)
    implementation(libs.systemuibars.tweaker)
    implementation(libs.sketch.compose)
    implementation(libs.sketch.ext.compose)
    implementation(libs.accompanist.drawablepainter)
    implementation(libs.eygraber.placeholder.material)
    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureMisc")
}

// Compose Destinations names every module helper Destination.kt. Keep this feature's
// package compatible with existing :app generated imports while making its Kotlin
// facade unique for R8 (DestinationKt -> FeatureMiscDestinationKt).
androidComponents {
    onVariants { variant ->
        val variantName = variant.name
        val capitalizedVariantName = variantName.replaceFirstChar { it.uppercase() }
        val renameTaskName = "renameFeatureMisc${capitalizedVariantName}DestinationHelper"
        val renameTask = tasks.register(renameTaskName) {
            dependsOn("ksp${capitalizedVariantName}Kotlin")
            doLast {
                val generatedDestinationHelper = layout.buildDirectory.file(
                    "generated/ksp/$variantName/kotlin/com/huanchengfly/tieba/post/ui/page/destinations/Destination.kt"
                ).get().asFile
                val renamedDestinationHelper = generatedDestinationHelper.parentFile.resolve("FeatureMiscDestination.kt")
                if (renamedDestinationHelper.exists()) {
                    renamedDestinationHelper.delete()
                }
                if (generatedDestinationHelper.exists()) {
                    generatedDestinationHelper.renameTo(renamedDestinationHelper)
                }

                val generatedNavArgsHelper = layout.buildDirectory.file(
                    "generated/ksp/$variantName/kotlin/com/huanchengfly/tieba/post/ui/page/NavArgsGetters.kt"
                ).get().asFile
                val renamedNavArgsHelper = generatedNavArgsHelper.parentFile.resolve("FeatureMiscNavArgsGetters.kt")
                if (renamedNavArgsHelper.exists()) {
                    renamedNavArgsHelper.delete()
                }
                if (generatedNavArgsHelper.exists()) {
                    generatedNavArgsHelper.renameTo(renamedNavArgsHelper)
                }
            }
        }
        tasks.configureEach {
            if (name == "compile${capitalizedVariantName}Kotlin") {
                dependsOn(renameTask)
            }
        }
    }
}
