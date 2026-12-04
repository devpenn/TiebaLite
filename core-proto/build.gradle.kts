plugins {
    alias(libs.plugins.tieba.android.compose.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.proto"
}

dependencies {
    api(libs.wire.runtime)
}
