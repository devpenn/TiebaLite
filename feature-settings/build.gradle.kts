plugins {
    alias(libs.plugins.tieba.android.compose.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.ksp)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.settings"
}

dependencies {
    api(project(":core-arch"))
    api(project(":core-data"))
    api(project(":core-ui"))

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
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.animation)
    implementation(libs.compose.material)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.gridlayout)
    implementation(libs.godaddy.color.picker)
    implementation(libs.com.jaredrummler.colorpicker)
    implementation(libs.accompanist.drawablepainter)
    implementation(libs.eygraber.placeholder.material)
    implementation(libs.sketch.compose)
    implementation(libs.sketch.ext.compose)

    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureSettings")
}
