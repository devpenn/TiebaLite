plugins {
    alias(libs.plugins.tieba.android.compose.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.thread"
}

dependencies {
    implementation(project(":core-ui"))
}
