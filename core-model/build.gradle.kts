plugins {
    alias(libs.plugins.tieba.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.google.gson)
    api(libs.kotlinx.serialization.json)
}
