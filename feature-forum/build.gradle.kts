plugins {
    alias(libs.plugins.tieba.android.feature)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.forum"
}

dependencies {
                implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core)

                                                                                    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureForum")
}
