plugins {
    alias(libs.plugins.tieba.android.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.arch"
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.viewmodel)
}
