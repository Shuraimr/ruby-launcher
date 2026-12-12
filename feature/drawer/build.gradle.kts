// App drawer feature module: full-screen AnchoredDraggable sheet, A-Z Turkish grid, scrubber, menus.
// Uygulama çekmecesi özellik modülü: tam ekran AnchoredDraggable katman, Türkçe A-Z ızgara, harf kaydırıcı, menüler.
plugins {
    alias(libs.plugins.ruby.android.feature)
}

android {
    namespace = "com.shurai.ruby.feature.drawer"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.platform)
}
