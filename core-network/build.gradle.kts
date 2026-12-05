plugins {
    alias(libs.plugins.tieba.android.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.network"
}

dependencies {
    api(project(":core-model"))
    api(project(":core-proto"))
    api(project(":core-data"))
    implementation(project(":core-api"))
    implementation(libs.okhttp3.core)
    implementation(libs.retrofit2.core)
    implementation(libs.retrofit2.converter.wire)
    implementation(libs.kotlinx.coroutines.android)
}
