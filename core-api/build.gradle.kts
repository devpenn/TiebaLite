plugins {
    alias(libs.plugins.tieba.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.api"
}

dependencies {
    api(project(":core-model"))
    implementation(libs.androidx.annotation)
    implementation(libs.hilt.android)
    implementation(libs.okhttp3.core)
    implementation(libs.retrofit2.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.collections.immutable)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    api(project(":core-proto"))
}
