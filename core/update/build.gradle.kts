// In-app updater: GitHub releases check, verified APK download, installer handoff, preferences.
// Uygulama içi güncelleyici: GitHub sürüm denetimi, doğrulanmış APK indirme, kurucu teslimi, tercihler.
plugins {
    alias(libs.plugins.ruby.android.library)
}

android {
    namespace = "com.shurai.ruby.core.update"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(libs.junit)
}
