// Wrappers around Android system APIs (LauncherApps, icons, shortcuts, roles…). No UI here.
// Android sistem API'lerinin sarmalayıcıları (LauncherApps, simgeler, kısayollar, roller…). Burada arayüz yok.
plugins {
    alias(libs.plugins.ruby.android.library)
}

android {
    namespace = "com.shurai.ruby.core.platform"
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
}
