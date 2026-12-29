import java.net.URI
import java.security.MessageDigest
import java.util.Properties
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

fun properties(path: String) = Properties().apply {
    val file = rootProject.layout.projectDirectory.file(path)
    load(providers.fileContents(file).asText.getOrElse("").reader())
}

// A release is signed only when all four are set. `docs/release.md` says where they come from.
val signing = listOf(
    "VOISHY_KEYSTORE",
    "VOISHY_KEYSTORE_PASSWORD",
    "VOISHY_KEY",
    "VOISHY_KEY_PASSWORD"
).map { providers.environmentVariable(it).orNull }

// Without the 362 MB model the offline build compiles but cannot score.
val withModel = providers.gradleProperty("voishy.model").get().toBoolean()

android {
    namespace = "com.capstonebangkit.voishy"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.capstonebangkit.voishy"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "2.0.0-beta1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SERVER", "\"\"")
    }

    // Only the offline build has the articles and the model. More differences come later.
    flavorDimensions += "mode"
    productFlavors {
        create("offline") {
            dimension = "mode"
            // The model needs a phone with 64 bits.
            ndk { abiFilters += "arm64-v8a" }
        }
        create("online") {
            dimension = "mode"
            applicationIdSuffix = ".online"
            val server = providers.gradleProperty("voishy.server").get()
            buildConfigField("String", "SERVER", "\"$server\"")
        }
    }

    val releaseKey = if (signing.any { it.isNullOrEmpty() }) {
        null
    } else {
        val (store, storePass, alias, keyPass) = signing.map { it.orEmpty() }
        signingConfigs.create("release") {
            storeFile = file(store)
            storePassword = storePass
            keyAlias = alias
            keyPassword = keyPass
        }
    }
    buildTypes {
        release {
            // R8 removes unused code and resources. Its rules are in `src/main/keepRules`.
            optimization { enable = true }
            signingConfig = releaseKey
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
    sourceSets.getByName("androidTestOffline").assets.srcDir("src/testOffline/resources")
    // Makes the APK smaller by about the half of ONNX Runtime.
    packaging { jniLibs { useLegacyPackaging = true } }
    // The app reads the model from the APK without a copy.
    androidResources { noCompress += "onnx" }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Android's Log does nothing in tests without Robolectric.
            isReturnDefaultValues = true
            all { it.environment("ORT_DISABLE_TELEMETRY", "1") }
        }
    }
}

room { schemaDirectory("$projectDir/schemas") }

/** Downloads files of the model release once, checks them, and gives them to the build. */
abstract class FetchModel : DefaultTask() {
    @get:Input
    abstract val release: Property<String>

    /** File name to SHA-256. */
    @get:Input
    abstract val files: MapProperty<String, String>

    @get:Internal
    abstract val downloads: DirectoryProperty

    @get:OutputDirectory
    abstract val out: DirectoryProperty

    @TaskAction
    fun fetch() {
        val target = out.get().asFile
        target.deleteRecursively()
        target.mkdirs()
        files.get().forEach { (name, sha256) ->
            val good = downloads.get().file("$sha256/$name").asFile
            if (!good.exists() || sha256(good) != sha256) {
                good.delete()
                good.parentFile.mkdirs()
                val part = File.createTempFile(name, ".part", good.parentFile)
                try {
                    val connection = URI("${release.get()}/$name").toURL().openConnection()
                    connection.connectTimeout = 30_000
                    connection.readTimeout = 30_000
                    connection.getInputStream().use { from ->
                        part.outputStream().use { from.copyTo(it) }
                    }
                    check(sha256(part) == sha256) { "$name is damaged or not the expected file" }
                    check(part.renameTo(good) || good.exists()) { "cannot save $good" }
                } finally {
                    part.delete()
                }
            }
            good.copyTo(File(target, name))
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { from ->
            val buffer = ByteArray(1 shl 16)
            generateSequence { from.read(buffer).takeIf { it >= 0 } }
                .forEach { digest.update(buffer, 0, it) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

// The log of GitHub has no test report, so it must say what was expected.
tasks.withType<Test>().configureEach { testLogging { exceptionFormat = TestExceptionFormat.FULL } }

androidComponents {
    val model = properties("gradle/model.properties")
    onVariants(selector().withFlavor("mode" to "offline")) { variant ->
        val fetch = tasks.register<FetchModel>("fetchModelFor${variant.name}") {
            release = model.getProperty("release")
            files = model.stringPropertyNames()
                .filter { it != "release" && (withModel || !it.endsWith(".onnx")) }
                .associateWith(model::getProperty)
            downloads = rootProject.layout.projectDirectory.dir(".gradle/model")
        }
        variant.sources.assets?.addGeneratedSourceDirectory(fetch, FetchModel::out)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    implementation(libs.datastore)
    implementation(libs.gson)
    implementation(libs.hilt.android)
    implementation(libs.hilt.viewmodel)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    "offlineImplementation"(libs.onnxruntime.android)
    "onlineImplementation"(libs.okhttp)
    "onlineImplementation"(libs.retrofit)
    "onlineImplementation"(libs.retrofit.gson)
    ksp(libs.hilt.compiler)
    ksp(libs.room.compiler)

    debugImplementation(libs.compose.test.manifest)

    androidTestImplementation(libs.android.test.junit)
    androidTestImplementation(libs.android.test.runner)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    "testOnlineImplementation"(libs.okhttp.server)
    // The same classes with a library for the laptop, for the test with the real model.
    if (withModel) "testOfflineImplementation"(libs.onnxruntime.laptop)
}
