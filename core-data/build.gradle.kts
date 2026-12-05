plugins {
    alias(libs.plugins.tieba.room)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.huanchengfly.tieba.post.core.data"
}

dependencies {
    api(project(":core-model"))
    api(project(":core-arch"))
    api(project(":core-api"))
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.runtime)
    implementation(libs.kotlinx.collections.immutable)
    testImplementation(libs.junit.junit)
}
