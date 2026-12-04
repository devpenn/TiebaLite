plugins {
    alias(libs.plugins.tieba.android.compose.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.misc"
}

dependencies {
    implementation(project(":core-ui"))
}
