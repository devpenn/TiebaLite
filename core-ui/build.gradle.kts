plugins {
    alias(libs.plugins.tieba.android.compose.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.ui"
}

dependencies {
    api(project(":core-data"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.animation)
    implementation(libs.compose.material)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.util)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.window)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.androidx.core)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.recyclerview)
    implementation(libs.airbnb.lottie.compose)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.sketch.core)
    implementation(libs.sketch.compose)
    implementation(libs.sketch.ext.compose)
    implementation(libs.accompanist.drawablepainter)
    implementation(libs.eygraber.placeholder.material)
    implementation(libs.androidx.constraintlayout.compose)
    implementation(libs.compose.destinations.core)
}
