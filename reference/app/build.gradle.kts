plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val cloudProjectRef = providers.gradleProperty("cloudProjectRef").orNull
if (cloudProjectRef != null) {
    require(Regex("[a-z0-9]{20}").matches(cloudProjectRef)) {
        "cloudProjectRef debe ser el identificador de 20 caracteres de tu proyecto Supabase."
    }
}
val cloudRunUrl = providers.gradleProperty("cloudRunUrl").orNull
if (cloudRunUrl != null) {
    require(cloudProjectRef == null) { "Elige Supabase o Google Cloud." }
    require(Regex("""https://[a-z0-9-]+(?:[.][a-z0-9-]+)*[.]run[.]app/?""").matches(cloudRunUrl)) {
        "Usa la URL HTTPS de Cloud Run sin la ruta /search-products."
    }
}
val hostedUrl = cloudRunUrl ?: cloudProjectRef?.let { "https://$it.supabase.co/functions/v1/" }
val localEdgeUrl = providers.gradleProperty("localEdgeUrl")
    .orElse("http://10.0.2.2:9000")
    .get()
val useLocalSearch = providers.gradleProperty("useLocalSearch")
    .map(String::toBoolean)
    .orElse(false)
    .get()

android {
    namespace = "com.apps.iatinyfish"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.apps.iatinyfish"
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        // 10.0.2.2 points from an Android emulator to the host computer.
        buildConfigField("String", "EDGE_RUNTIME_BASE_URL", "\"$localEdgeUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            if (hostedUrl != null) {
                buildConfigField("String", "EDGE_RUNTIME_BASE_URL", "\"${hostedUrl}\"")
            }
            buildConfigField("boolean", "USE_CLOUD", (hostedUrl != null).toString())
            buildConfigField("boolean", "USE_REMOTE_DEALS", (useLocalSearch || hostedUrl != null).toString())
        }
        release {
            optimization {
                enable = false
            }
            buildConfigField("boolean", "USE_CLOUD", "false")
            // A release build must not depend on a developer's local runtime.
            buildConfigField("boolean", "USE_REMOTE_DEALS", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
