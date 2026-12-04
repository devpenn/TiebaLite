plugins {
    alias(libs.plugins.tieba.kotlin.jvm)
}

dependencies {
    api(libs.google.gson)
    api(libs.kotlinx.serialization.json)
}
