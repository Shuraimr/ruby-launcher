// RUBY design tokens, theme, icons, wallpaper and shared Compose components.
// RUBY tasarım token'ları, tema, simgeler, duvar kâğıdı ve ortak Compose bileşenleri.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.ruby.core.designsystem"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.robolectric)
}
