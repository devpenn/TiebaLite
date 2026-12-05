import com.google.devtools.ksp.gradle.KspExtension

plugins {
    id("tieba-android-library")
    id("com.google.devtools.ksp")
}

extensions.configure<KspExtension> {
    arg("room.schemaLocation", "$projectDir/schemas")
}
