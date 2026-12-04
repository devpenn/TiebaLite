plugins {
    alias(libs.plugins.tieba.android.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.network"
}

dependencies {
    implementation(libs.okhttp3.core)
    implementation(libs.retrofit2.core)
    implementation(libs.retrofit2.converter.wire)
    implementation(libs.kotlinx.coroutines.android)
}
