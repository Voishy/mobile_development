import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val local = Properties().apply {
    val file = rootProject.layout.projectDirectory.file("local.properties")
    load(providers.fileContents(file).asText.getOrElse("").reader())
}

android {
    namespace = "com.capstonebangkit.voishy"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.capstonebangkit.voishy"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "2.0.0-alpha1"
        buildConfigField("String", "BASE_URL_MOVIE", "\"https://api.themoviedb.org/3/\"")
        buildConfigField(
            "String",
            "BASE_URL_ARTICLE",
            "\"https://us-central1-restapifirebase-70de4.cloudfunctions.net/app/api/\""
        )
        // Without a key the app shows no films.
        val key = local.getProperty("tmdb.key", "")
        buildConfigField("String", "API_KEY_MOVIE", "\"$key\"")
    }

    // Both builds are still the same. Their differences come with the refactoring.
    flavorDimensions += "mode"
    productFlavors {
        create("offline") { dimension = "mode" }
        create("online") {
            dimension = "mode"
            applicationIdSuffix = ".online"
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Android's Log does nothing in tests without Robolectric.
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.coil.compose)
    implementation(libs.compose.icons)
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    implementation(libs.datastore)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.navigation.compose)
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)

    debugImplementation(libs.compose.test.manifest)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
