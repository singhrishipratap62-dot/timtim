import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

fun props(name: String) = Properties().apply {
    rootProject.file(name).takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

val branding = props("branding.properties")
val secrets = props("secrets.properties") // git-ignored; see secrets.properties.example

/** secrets.properties first, then an environment variable, then [default]. */
fun secret(key: String, default: String = ""): String =
    secrets.getProperty(key)?.takeIf { it.isNotBlank() } ?: System.getenv(key)?.takeIf { it.isNotBlank() } ?: default

android {
    namespace = "app.glow"
    compileSdk = 37

    defaultConfig {
        applicationId = branding.getProperty("applicationId")
        minSdk = 26
        targetSdk = 36
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        resValue("string", "app_name", branding.getProperty("appName"))
        buildConfigField("String", "APP_NAME", "\"${branding.getProperty("appName")}\"")
        buildConfigField("String", "MASCOT", "\"${branding.getProperty("mascotName")}\"")
        buildConfigField("String", "SUPPORT_EMAIL", "\"${branding.getProperty("supportEmail", "")}\"")
        buildConfigField("String", "PRIVACY_URL", "\"${branding.getProperty("privacyPolicyUrl", "")}\"")

        // The defaults are Google's public test ids: they show test ads and earn nothing.
        manifestPlaceholders["admobAppId"] = secret("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")
        buildConfigField("String", "AD_BANNER", "\"${secret("ADMOB_BANNER_ID", "ca-app-pub-3940256099942544/9214589741")}\"")
        buildConfigField("String", "AD_REWARDED", "\"${secret("ADMOB_REWARDED_ID", "ca-app-pub-3940256099942544/5224354917")}\"")
        buildConfigField("String", "REVENUECAT_KEY", "\"${secret("REVENUECAT_KEY")}\"")
    }

    signingConfigs {
        if (secret("KEYSTORE_FILE").isNotEmpty()) create("release") {
            storeFile = file(secret("KEYSTORE_FILE"))
            storePassword = secret("KEYSTORE_PASSWORD")
            keyAlias = secret("KEY_ALIAS")
            keyPassword = secret("KEY_PASSWORD")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        warningsAsErrors = false
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    debugImplementation(libs.compose.tooling)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coroutines.android)
    implementation(libs.ads)
    implementation(libs.revenuecat)

    androidTestImplementation(libs.test.ext)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.uiautomator)
}
