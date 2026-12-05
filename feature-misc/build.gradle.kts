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
    arg("compose-destinations.codeGenPackageName", "com.huanchengfly.tieba.post.feature.misc")
}
