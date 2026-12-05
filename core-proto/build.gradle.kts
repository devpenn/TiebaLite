plugins {
    alias(libs.plugins.tieba.android.library)
    alias(libs.plugins.wire)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.proto"
}

wire {
    sourcePath {
        srcDir("src/main/protos")
    }

    kotlin {
        android = true
    }
}

dependencies {
    api(libs.wire.runtime)
}
