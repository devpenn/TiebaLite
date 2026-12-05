import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "com.huanchengfly.tieba.buildlogic"

dependencies {
    implementation(libs.logic.android.gradle.plugin)
    implementation(libs.logic.compose.compiler.gradle.plugin)
    implementation(libs.logic.kotlin.gradle.plugin)
    implementation(libs.logic.kotlin.gradle.plugin)
    implementation(libs.logic.ksp.gradle.plugin)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}
