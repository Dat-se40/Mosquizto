import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.dagger.hilt)
    alias(libs.plugins.ksp)
}

// -P properties take precedence over environment variables. Endpoints are public APK data.
fun buildSetting(property: String, environment: String, fallback: String = ""): String =
    providers.gradleProperty(property).orElse(providers.environmentVariable(environment))
        .orElse(fallback).get().trim()

fun endpoint(value: String, name: String, schemes: Set<String>, trailingSlash: Boolean = false): String {
    if (value.isEmpty()) return value // Missing release settings are checked before release builds.
    val uri = runCatching { URI(value) }.getOrNull()
    require(uri != null && uri.scheme in schemes && !uri.host.isNullOrBlank() &&
        uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
        value.none { it.isWhitespace() } && (!trailingSlash || value.endsWith("/"))) {
        "$name must be an absolute URL using $schemes, without credentials/query/fragment" +
            if (trailingSlash) ", ending in /" else ""
    }
    return value
}

fun javaString(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val debugApiUrl = endpoint(buildSetting("debugApiUrl", "DEBUG_API_URL", "http://10.0.2.2:8080/"),
    "debugApiUrl", setOf("http", "https"), true)
val debugWsUrl = endpoint(buildSetting("debugWsUrl", "DEBUG_WS_URL", "ws://10.0.2.2:8080/ws-connection"),
    "debugWsUrl", setOf("ws", "wss"))
require(debugApiUrl.isNotBlank() && debugWsUrl.isNotBlank()) { "Debug endpoints must not be empty" }
val releaseApiUrl = endpoint(buildSetting("releaseApiUrl", "RELEASE_API_URL"),
    "releaseApiUrl", setOf("https"), true)
val releaseWsUrl = endpoint(buildSetting("releaseWsUrl", "RELEASE_WS_URL"),
    "releaseWsUrl", setOf("wss"))

// Stable vMAJOR.MINOR.PATCH releases: monotonically increasing code, independent of CI reruns.
val appVersion = buildSetting("appVersion", "APP_VERSION", "1.0.0")
require(Regex("(0|[1-9][0-9]{0,3})\\.(0|[1-9][0-9]{0,2})\\.(0|[1-9][0-9]{0,2})").matches(appVersion)) {
    "appVersion must be MAJOR.MINOR.PATCH (major <= 2099; minor/patch <= 999)"
}
val (major, minor, patch) = appVersion.split('.').map(String::toInt)
val appVersionCode = major * 1_000_000 + minor * 1_000 + patch
require(major <= 2099 && appVersionCode > 0) { "appVersion is outside the supported versionCode range" }

val keystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull

android {
    namespace = "com.example.mosquizto"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.example.mosquizto"
        minSdk = 27
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersion

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", javaString(debugApiUrl))
            buildConfigField("String", "WS_URL", javaString(debugWsUrl))
            manifestPlaceholders["usesCleartextTraffic"] = "true"
        }
        release {
            buildConfigField("String", "API_BASE_URL", javaString(releaseApiUrl))
            buildConfigField("String", "WS_URL", javaString(releaseWsUrl))
            manifestPlaceholders["usesCleartextTraffic"] = "false"
            if (!keystorePath.isNullOrBlank()) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
        viewBinding = true
    }
}

val validateReleaseConfig = tasks.register("validateReleaseConfig") {
    doLast {
        require(releaseApiUrl.isNotBlank() && releaseWsUrl.isNotBlank()) {
            "Release requires releaseApiUrl/RELEASE_API_URL and releaseWsUrl/RELEASE_WS_URL; no production defaults exist"
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validateReleaseConfig)
}

// Force Gradle to use a full JDK (including jlink) via Toolchains.
// This solves the "jlink executable does not exist" issue by ignoring the IDE's JRE.
kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("de.hdodenhof:circleimageview:3.1.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    
    implementation(libs.work.runtime)
    implementation(libs.hilt.work)
    implementation(libs.play.services.maps3d)
    ksp(libs.hilt.work.compiler)
    
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.navigation.fragment.ktx)
    implementation(libs.navigation.ui.ktx)
    
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.ui.test.junit4)
    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    
    // Lifecycle (ViewModel & LiveData)
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.10.0")
    implementation("androidx.lifecycle:lifecycle-livedata:2.10.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.github.NaikSoftware:StompProtocolAndroid:1.6.6")
    implementation("io.reactivex.rxjava2:rxjava:2.2.21")
    implementation("io.reactivex.rxjava2:rxandroid:2.1.1")
    implementation("org.greenrobot:eventbus:3.3.1")
    implementation("com.squareup.picasso:picasso:2.8")
    implementation("com.cloudinary:cloudinary-android:3.1.2")
}
