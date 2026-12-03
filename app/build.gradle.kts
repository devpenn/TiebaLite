import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// 读取 version.properties（版本单一来源，规则见 README「版本管理」）
val versionProps = Properties().apply {
    file("${rootProject.projectDir}/version.properties").inputStream().use { load(it) }
}

fun versionProp(key: String): String = versionProps.getProperty(key).trim()

val versionMajor = versionProp("version.major").toInt()
val versionMinor = versionProp("version.minor").toInt()
val versionPatch = versionProp("version.patch").toInt()
val versionPhase = versionProp("version.phase")          // alpha/beta/rc；空 = stable
val versionBuild = versionProp("version.build").toInt()

// versionName：X.Y.Z[-phase.N]（stable 无后缀）
var applicationVersionName = buildString {
    append("$versionMajor.$versionMinor.$versionPatch")
    if (versionPhase.isNotEmpty()) append("-$versionPhase.$versionBuild")
}

// versionCode：EPOCH + MAJOR*1_0000_0000 + MINOR*100_0000 + PATCH*1_0000 + build
// EPOCH=2026-12 版本纪元重置点（旧体系历史上限约 4.2 亿，10 亿起步保证单调）
val VERSION_CODE_EPOCH = 1_000_000_000L
val applicationVersionCode =
    (VERSION_CODE_EPOCH + versionMajor * 100_000_000L + versionMinor * 1_000_000L +
        versionPatch * 10_000L + versionBuild).toInt()

// 读取 keystore.properties（如果存在）
val keystorePropertiesFile = file("${rootProject.projectDir}/keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose.compiler)
    //alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.wire)
}

val sha: String? = System.getenv("GITHUB_SHA")
val isCI: String? = System.getenv("CI")
val isSelfBuild = isCI.isNullOrEmpty() || !isCI.equals("true", ignoreCase = true)
if (!isSelfBuild && !sha.isNullOrEmpty()) {
    applicationVersionName += "+${sha.substring(0, 7)}"
}

wire {
    sourcePath {
        srcDir("src/main/protos")
    }

    kotlin {
        android = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    buildToolsVersion = "37.0.0"
    // Compose 1.13.0 等依赖要求 SDK 37.1（AGP 小版本 SDK 属性）
    compileSdk = 37
    compileSdkMinor = 1
    defaultConfig {
        applicationId = "com.huanchengfly.tieba.post"
        minSdk = 24
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = applicationVersionCode
        versionName = applicationVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        manifestPlaceholders["is_self_build"] = "$isSelfBuild"
    }
    buildFeatures {
        compose = true
        buildConfig = true
        viewBinding = true
    }
    signingConfigs {
        val keystoreFile = keystoreProperties.getProperty("keystore.file", "")
        if (keystoreFile.isNotBlank()) {
            create("config") {
                storeFile = file(File(rootDir, keystoreFile))
                storePassword = keystoreProperties.getProperty("keystore.password")
                keyAlias = keystoreProperties.getProperty("keystore.key.alias")
                keyPassword = keystoreProperties.getProperty("keystore.key.password")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }
    buildTypes {
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
            isJniDebuggable = true
        }
        release {
            isMinifyEnabled = true
            // 关闭资源收缩：收缩器对 resolveAttribute 动态主题引用追踪不足，
            // 曾把主题颜色资源误删（R 字段置 0），启动渲染时 getColor(0x0) 稳定崩溃。
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            isDebuggable = false
            isJniDebuggable = false
        }
        all {
            signingConfig =
                if (signingConfigs.any { it.name == "config" })
                    signingConfigs.getByName("config")
                else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        targetCompatibility = JavaVersion.VERSION_17
        sourceCompatibility = JavaVersion.VERSION_17
    }
    composeCompiler {
        metricsDestination.set(layout.buildDirectory.dir("compose_metrics"))
        reportsDestination.set(layout.buildDirectory.dir("compose_metrics"))

        stabilityConfigurationFiles.set(
            listOf(rootProject.layout.projectDirectory.file("compose_stability_configuration.txt"))
        )
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "DebugProbesKt.bin"
        }
    }
    namespace = "com.huanchengfly.tieba.post"
}


kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    //Local Files
//    implementation fileTree(include: ["*.jar"], dir: "libs")

    implementation(libs.net.swiftzer.semver.semver)
    implementation(libs.godaddy.color.picker)

    implementation(libs.airbnb.lottie)
    implementation(libs.airbnb.lottie.compose)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)


    api(libs.wire.runtime)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.accompanist.drawablepainter)

    // Replaced deprecated Accompanist modules with official/third-party alternatives
    implementation(libs.eygraber.placeholder.material)
    implementation(libs.systemuibars.tweaker)

    implementation(libs.sketch.core)
    implementation(libs.sketch.compose)
    implementation(libs.sketch.ext.compose)
    implementation(libs.sketch.gif)
    implementation(libs.sketch.okhttp)

    implementation(libs.zoomimage.compose.sketch)

    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))

    runtimeOnly(libs.compose.runtime.tracing)
    implementation(libs.compose.animation)
    implementation(libs.compose.animation.graphics)
    implementation(libs.compose.material)
    implementation(libs.compose.material.navigation)
    implementation(libs.compose.material.icons.core)
    // Optional - Add full set of material icons
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.util)
//    implementation "androidx.compose.material3:material3"

    // Android Studio Preview support
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // UI Tests
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugRuntimeOnly(libs.compose.ui.test.manifest)

    implementation(libs.androidx.constraintlayout.compose)

    implementation(libs.github.oaid)

    implementation(libs.org.jetbrains.annotations)

    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlin.reflect)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    //AndroidX
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.gridlayout)
    implementation(libs.androidx.palette)
    implementation(libs.androidx.window)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.swiperefreshlayout)

    //Test
    testImplementation(libs.junit.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestRuntimeOnly(libs.androidx.test.runner)


    implementation(libs.google.material)

    implementation(libs.okhttp3.core)
    implementation(libs.retrofit2.core)
    implementation(libs.retrofit2.converter.wire)

    implementation(libs.google.gson)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.com.jaredrummler.colorpicker)

    implementation(libs.github.matisse)
    implementation(libs.xx.permissions) {
        // XXPermissions POM 遗留的 support 库传递依赖，与 AndroidX 重复类冲突
        exclude(group = "com.android.support")
    }
    implementation(libs.com.gyf.immersionbar.immersionbar)

    implementation(libs.com.github.yalantis.ucrop)

    //implementation(libs.com.jakewharton.butterknife)
    //ksp(libs.com.jakewharton.butterknife.compiler)

    // ksp(libs.kotlin.metadata.jvm)
}


// ============================================================
// 版本管理 task（规则见 README「版本管理」）
//  - versionNext  ：构建序号 +1（每次出包前执行）
//  - versionBump  ：升级 MAJOR/MINOR/PATCH，build 归 0（-Ptype=major|minor|patch）
//  - versionPhase ：切换发布阶段，build 归 0（-Pphase=alpha|beta|rc|stable）
// ============================================================

fun updateVersionProps(transform: (Properties) -> Unit) {
    val propsFile = rootProject.file("version.properties")
    val props = Properties().apply { propsFile.inputStream().use { load(it) } }
    transform(props)
    val header = """
        # ============================================================
        # 版本定义（单一来源 / Single Source of Truth）
        # 规则详见 README.md「版本管理」章节
        # ============================================================
    """.trimIndent()
    propsFile.writeText(
        header + "\n" + props.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key}=${it.value}" } + "\n"
    )
}

tasks.register("versionNext") {
    group = "version"
    description = "构建序号 +1（每次出包前执行）"
    doLast {
        val next = versionBuild + 1
        updateVersionProps { it.setProperty("version.build", next.toString()) }
        println("version.build = $next")
    }
}

tasks.register("versionBump") {
    group = "version"
    description = "升级版本段（-Ptype=major|minor|patch，build 归 0）"
    doLast {
        val type = (project.findProperty("type") as String?) ?: "patch"
        val (major, minor, patch) = listOf(versionMajor, versionMinor, versionPatch)
        val next = when (type) {
            "major" -> Triple(major + 1, 0, 0)
            "minor" -> Triple(major, minor + 1, 0)
            "patch" -> Triple(major, minor, patch + 1)
            else -> throw GradleException("非法 type=$type，可选 major|minor|patch")
        }
        updateVersionProps {
            it.setProperty("version.major", next.first.toString())
            it.setProperty("version.minor", next.second.toString())
            it.setProperty("version.patch", next.third.toString())
            it.setProperty("version.build", "0")
        }
        println("version = ${next.first}.${next.second}.${next.third}（build 归 0，出包前执行 versionNext）")
    }
}

tasks.register("versionPhase") {
    group = "version"
    description = "切换发布阶段（-Pphase=alpha|beta|rc|stable，build 归 0）"
    doLast {
        val phase = (project.findProperty("phase") as String?) ?: "stable"
        require(phase in setOf("alpha", "beta", "rc", "stable")) { "非法 phase=$phase" }
        updateVersionProps {
            // stable 置空表示正式版
            it.setProperty("version.phase", if (phase == "stable") "" else phase)
            it.setProperty("version.build", "0")
        }
        println("phase = ${if (phase == "stable") "stable（正式版）" else phase}（build 归 0，出包前执行 versionNext）")
    }
}
