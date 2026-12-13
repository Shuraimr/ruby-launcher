// Unified search feature module: extensible SearchProvider contract, Turkish-aware app search, web search and overlay UI.
// Birleşik arama özellik modülü: genişletilebilir SearchProvider sözleşmesi, Türkçe duyarlı uygulama araması, web araması ve katman arayüzü.
plugins {
    alias(libs.plugins.ruby.android.feature)
}

android {
    namespace = "com.shurai.ruby.feature.search"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.platform)

    testImplementation(libs.robolectric)
}
