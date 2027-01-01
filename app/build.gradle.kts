import java.io.File

plugins { id("com.android.application") }

val anahtar = System.getenv("MYG_KEYSTORE_FILE")?.let(::File)?.takeIf { it.exists() }
val surumNo = System.getenv("MYG_VERSION")?.toIntOrNull() ?: 1

android {
    namespace = "com.myg.tvkumanda"
    compileSdk = 36
    buildToolsVersion = "37.0.0"
    defaultConfig {
        applicationId = "com.myg.tvkumanda"
        minSdk = 28 // BluetoothHidDevice Android 9 ile geldi
        targetSdk = 36
        versionCode = surumNo
        versionName = "1.0.$surumNo"
    }
    packaging { resources.excludes += "META-INF/**" }
    signingConfigs {
        if (anahtar != null) create("yayin") {
            storeFile = anahtar
            storePassword = System.getenv("MYG_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("MYG_KEY_ALIAS")
            keyPassword = System.getenv("MYG_KEY_PASSWORD")
        }
    }
    // Anahtar yalnızca GitHub Actions'ta var; yerel derleme debug anahtarıyla imzalanır
    buildTypes { release { signingConfig = signingConfigs.getByName(if (anahtar != null) "yayin" else "debug"); isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation("dev.mobile:dadb:2.0.0") // TV'ye ağ üzerinden ADB
}
