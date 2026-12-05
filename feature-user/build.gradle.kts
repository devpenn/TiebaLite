plugins {
    alias(libs.plugins.tieba.android.feature)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.user"
}

dependencies {

                                                                        implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
            implementation(libs.com.github.yalantis.ucrop)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureUser")
}
