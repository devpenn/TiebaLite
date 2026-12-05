plugins {
    alias(libs.plugins.tieba.android.feature)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.huanchengfly.tieba.post.feature.thread"
}

dependencies {
                implementation(project(":core-network"))

                                                                        implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit.junit)
}

ksp {
    arg("compose-destinations.mode", "destinations")
    arg("compose-destinations.moduleName", "featureThread")
}
