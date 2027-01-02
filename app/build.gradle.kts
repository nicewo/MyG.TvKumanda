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
    buildFeatures { buildConfig = true }
    // Anahtar yalnızca GitHub Actions'ta var; yerel derleme debug anahtarıyla imzalanır
    buildTypes {
        debug { buildConfigField("boolean", "SITE_SURUMU", "true") }
        release {
            signingConfig = signingConfigs.getByName(if (anahtar != null) "yayin" else "debug"); isMinifyEnabled = false
            buildConfigField("boolean", "SITE_SURUMU", "true")
        }
        // Play paketi (AAB): release ile aynı imza ve applicationId, kendini güncellemez
        create("play") {
            initWith(getByName("release"))
            buildConfigField("boolean", "SITE_SURUMU", "false")
        }
    }
    // Güncelleyici: site derlemelerinde src/site, play'de src/play içindeki boş karşılığı
    sourceSets {
        listOf("debug", "release").forEach { getByName(it).kotlin.directories.add("src/site/java") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation("dev.mobile:dadb:2.0.0") // TV'ye ağ üzerinden ADB
}
