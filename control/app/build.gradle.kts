import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.launchermaster.control"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.launchermaster.control"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        // Clave pública: no da permisos por sí sola, los datos los protege el servidor
        buildConfigField("String", "SUPABASE_URL", "\"https://lnsxtxtapxcnvablkbhs.supabase.co\"")
        buildConfigField("String", "SUPABASE_KEY", "\"sb_publishable_bwsSXbWtRa6WukJJa4qHaA_anVcoSuW\"")
    }
    signingConfigs {
        val names = Properties().apply { file("../../ZalithLauncher/gradle.properties").inputStream().use { load(it) } }
        create("prueba") {
            storeFile = file("../../ZalithLauncher/zalith_launcher_debug.jks")
            storePassword = names.getProperty("default_store_password")
            keyAlias = "movtery_zalith_debug"
            keyPassword = names.getProperty("default_key_password")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("prueba")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    testImplementation("junit:junit:4.13.2")
}
