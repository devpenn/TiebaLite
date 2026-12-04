plugins {
    alias(libs.plugins.tieba.room)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.data"
}

dependencies {
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
