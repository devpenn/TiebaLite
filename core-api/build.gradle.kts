plugins {
    alias(libs.plugins.tieba.android.library)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.api"
}

dependencies {
    api(project(":core-model"))
    implementation(libs.androidx.annotation)
    api(project(":core-proto"))
    api(project(":core-network"))
}
