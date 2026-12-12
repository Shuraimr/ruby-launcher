// Settings feature module: single grouped-card settings screen for appearance, default home and about.
// Ayarlar özellik modülü: görünüm, varsayılan ana ekran ve hakkında için gruplu kartlı tek ekran.
plugins {
    alias(libs.plugins.ruby.android.feature)
}

android {
    namespace = "com.shurai.ruby.feature.settings"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.platform)
    implementation(projects.core.update)
}
