plugins {
    alias(libs.plugins.tieba.android.compose.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.ksp)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.search"
}

dependencies {
    implementation(project(":core-ui"))
    implementation(project(":core-api"))
    implementation(project(":core-data"))

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureSearch")
}
