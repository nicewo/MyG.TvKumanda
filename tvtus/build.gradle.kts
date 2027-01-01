plugins { id("com.android.application") }
android {
    namespace = "com.myg.tvtus"
    compileSdk = 36
    buildToolsVersion = "37.0.0"
    defaultConfig { applicationId = "com.myg.tvtus"; minSdk = 29; targetSdk = 34; versionCode = 1; versionName = "1" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
