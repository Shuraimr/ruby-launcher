// Home screen feature module: single-page grid, at-a-glance header, floating dock+search panel and menus.
// Ana ekran özellik modülü: tek sayfa ızgara, bir bakışta başlık, yüzen dock+arama paneli ve menüler.
plugins {
    alias(libs.plugins.ruby.android.feature)
}

android {
    namespace = "com.shurai.ruby.feature.home"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.platform)
}
