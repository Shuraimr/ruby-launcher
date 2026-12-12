// ruby.android.feature: a feature module = library + Compose + Koin + lifecycle + core:designsystem + core:model.
// Feature modules never depend on each other; `app` wires them together.
// ruby.android.feature: özellik modülü = kütüphane + Compose + Koin + lifecycle + core:designsystem + core:model.
// Özellik modülleri birbirine bağlanmaz; onları `app` birleştirir.

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("ruby.android.library")
            pluginManager.apply("ruby.android.compose")

            val catalog = libs
            dependencies {
                add("implementation", project(":core:designsystem"))
                add("implementation", project(":core:model"))

                add("implementation", platform(catalog.lib("koin-bom")))
                add("implementation", catalog.lib("koin-android"))
                add("implementation", catalog.lib("koin-androidx-compose"))

                add("implementation", catalog.lib("androidx-lifecycle-runtime-compose"))
                add("implementation", catalog.lib("androidx-lifecycle-viewmodel-compose"))
                add("implementation", catalog.lib("androidx-activity-compose"))
                add("implementation", catalog.lib("kotlinx-coroutines-android"))

                add("testImplementation", catalog.lib("kotlinx-coroutines-test"))
            }
        }
    }
}
