plugins {
    alias(libs.plugins.tieba.android.feature)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.misc"
}

dependencies {
                implementation(libs.kotlin.reflect)
    implementation(libs.zoomimage.compose.sketch)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)

                                                                        implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit.junit)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureMisc")
    arg("compose-destinations.codeGenPackageName", "com.huanchengfly.tieba.post.feature.misc")
}
