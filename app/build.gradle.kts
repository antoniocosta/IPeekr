plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "net.uncorp.ipeekr"
    compileSdk = 37

    defaultConfig {
        applicationId = "net.uncorp.ipeekr"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // IPeekr's own release key lives outside the repo: ~/.config/signing/ipeekr/release.jks, with storePassword,
    // keyAlias and keyPassword in signing.properties next to it. It signs debug and release alike, so either
    // installs over the other. Without that folder (a clean clone elsewhere) Gradle's debug key signs both.
    val signingDir = File(System.getProperty("user.home"), ".config/signing/ipeekr")
    val releaseKey = File(signingDir, "release.jks").takeIf { it.isFile }
    if (releaseKey != null) {
        val props: Map<String, String> = File(signingDir, "signing.properties").takeIf { it.isFile }
            ?.readLines().orEmpty().mapNotNull { line ->
                line.split("=", limit = 2).takeIf { it.size == 2 && !line.startsWith("#") }?.let { it[0].trim() to it[1].trim() }
            }.toMap()
        val missing = listOf("storePassword", "keyAlias", "keyPassword").filter { props[it].isNullOrEmpty() }
        if (missing.isNotEmpty()) throw GradleException("$releaseKey found but $signingDir/signing.properties lacks $missing")
        signingConfigs.create("ipeekr") {
            storeFile = releaseKey
            storePassword = props.getValue("storePassword")
            keyAlias = props.getValue("keyAlias")
            keyPassword = props.getValue("keyPassword")
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }
    val appSigning = signingConfigs.findByName("ipeekr") ?: signingConfigs.getByName("debug")

    buildTypes {
        debug {
            signingConfig = appSigning
        }
        release {
            signingConfig = appSigning
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.work.runtime.ktx)
    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.lifecycle.runtime.compose)

    testImplementation(libs.junit)
}
