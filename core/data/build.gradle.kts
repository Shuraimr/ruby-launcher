// Persistence and repositories: Room (home layout), DataStore (settings), app list with hidden-app filter.
// Kalıcılık ve repository'ler: Room (ana ekran yerleşimi), DataStore (ayarlar), gizli uygulama süzgeçli liste.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.shurai.ruby.core.data"

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.platform)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.robolectric)
}
