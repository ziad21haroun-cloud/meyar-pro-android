import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val projectProperties = Properties()
val propertiesFile = rootProject.file("local.properties")
if (propertiesFile.isFile) {
    propertiesFile.inputStream().use { input ->
        projectProperties.load(input)
    }
}

val keystoreProperties = Properties()
val keystoreFile = rootProject.file("keystore.properties")
if (keystoreFile.isFile) {
    keystoreFile.inputStream().use { input ->
        keystoreProperties.load(input)
    }
}

fun buildConfigValue(name: String): String {
    val raw = System.getenv(name) ?: projectProperties.getProperty(name, "")
    return "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

fun signingValue(envKey: String, propKey: String): String? =
    System.getenv(envKey)?.takeIf(String::isNotBlank)
        ?: keystoreProperties.getProperty(propKey)?.takeIf(String::isNotBlank)

android {
    namespace = "com.meyarpro.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.meyarpro.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "SUPABASE_URL", buildConfigValue("SUPABASE_URL"))
        buildConfigField("String", "SUPABASE_ANON_KEY", buildConfigValue("SUPABASE_ANON_KEY"))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", buildConfigValue("SUPABASE_PUBLISHABLE_KEY"))
        buildConfigField("String", "LICENSE_PUBLIC_JWK", buildConfigValue("LICENSE_PUBLIC_JWK"))
    }

    val releaseStorePath = signingValue("KEYSTORE_PATH", "storeFile")
    val releaseStorePassword = signingValue("KEYSTORE_PASSWORD", "storePassword")
    val releaseKeyAlias = signingValue("KEY_ALIAS", "keyAlias")
    val releaseKeyPassword = signingValue("KEY_PASSWORD", "keyPassword")

    signingConfigs {
        if (releaseStorePath != null && releaseStorePassword != null &&
            releaseKeyAlias != null && releaseKeyPassword != null
        ) {
            create("release") {
                storeFile = file(releaseStorePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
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

    kotlinOptions {
        jvmTarget = "17"
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.ui:ui-text-google-fonts") // جديد: للخطوط
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.1")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("com.google.zxing:core:3.5.3") // جديد: للباركود في الطباعة

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
