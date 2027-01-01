pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "MyG.TvKumanda"
include(":app")
include(":tvbagla") // TV tarafında tek seferlik HID bağlama yardımcısı
include(":tvtus") // TV: EXIT (KEYCODE_TV) tuşunu ana ekrana çevirir
