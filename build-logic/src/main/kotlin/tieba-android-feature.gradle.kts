import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    id("tieba-android-compose-library")
    id("com.google.devtools.ksp")
}

val libs = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")

dependencies {
    implementation(project(":core-ui"))
    implementation(project(":core-api"))
    implementation(project(":core-data"))
    implementation(libs.findLibrary("kotlinx-serialization-json").get())
    implementation(libs.findLibrary("kotlinx-collections-immutable").get())
    implementation(libs.findLibrary("compose-destinations-core").get())
    ksp(libs.findLibrary("compose-destinations-ksp").get())

    implementation(platform(libs.findLibrary("compose-bom").get()))
    implementation(libs.findLibrary("compose-animation").get())
    implementation(libs.findLibrary("compose-material").get())
    implementation(libs.findLibrary("compose-material-icons-core").get())
    implementation(libs.findLibrary("compose-material-icons-extended").get())
    implementation(libs.findLibrary("compose-ui").get())
    implementation(libs.findLibrary("compose-ui-tooling-preview").get())
    implementation(libs.findLibrary("compose-animation-graphics").get())
    implementation(libs.findLibrary("airbnb-lottie-compose").get())
    implementation(libs.findLibrary("androidx-constraintlayout-compose").get())
    implementation(libs.findLibrary("systemuibars-tweaker").get())
    implementation(libs.findLibrary("sketch-compose").get())
    implementation(libs.findLibrary("sketch-ext-compose").get())
    implementation(libs.findLibrary("accompanist-drawablepainter").get())
    implementation(libs.findLibrary("eygraber-placeholder-material").get())
}
