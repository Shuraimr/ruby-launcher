// Application module: wires Koin, Navigation 3, MainActivity (HOME intent) and all feature modules.
// Uygulama modülü: Koin, Navigation 3, MainActivity (HOME intent) ve tüm özellik modüllerini birleştirir.
plugins {
    alias(libs.plugins.ruby.android.application)
    alias(libs.plugins.ruby.android.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.shurai.ruby"

    defaultConfig {
        applicationId = "com.shurai.ruby"
        versionCode = 7
        versionName = "0.3.1"
    }

    // Robolectric needs merged resources to draw real screens in screenshot tests.
    // Robolectric, ekran görüntüsü testlerinde gerçek ekranları çizmek için birleşik kaynaklara ihtiyaç duyar.
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(projects.core.platform)
    implementation(projects.core.update)

    implementation(projects.feature.home)
    implementation(projects.feature.drawer)
    implementation(projects.feature.search)
    implementation(projects.feature.settings)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
