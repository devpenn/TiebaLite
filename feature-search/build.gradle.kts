plugins {
    alias(libs.plugins.tieba.android.compose.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.search"
}

dependencies {
    implementation(project(":core-ui"))
}
