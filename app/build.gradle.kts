// Application module: wires Koin, Navigation 3, MainActivity (HOME intent) and all feature modules.
// Uygulama modülü: Koin, Navigation 3, MainActivity (HOME intent) ve tüm özellik modüllerini birleştirir.
plugins {
    alias(libs.plugins.ruby.android.application)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.ruby"

    defaultConfig {
        applicationId = "com.shurai.ruby"
        versionCode = 4
        versionName = "0.1.3"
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
}
