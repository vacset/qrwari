import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val keystoreProperties = mutableMapOf<String, String>()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.readLines().forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isNotEmpty() && !line.startsWith("#")) {
            val idx = line.indexOf('=')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                keystoreProperties[key] = value
            }
        }
    }
}
val hasReleaseSigning = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    .all { !keystoreProperties[it].isNullOrBlank() }

android {
    namespace = "me.seta.vacset.qrwari"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "me.seta.vacset.qrwari"
        minSdk = 29
        targetSdk = 36
        versionCode = 5
        versionName = "2.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                val rawStoreFile = keystoreProperties.getValue("storeFile")
                    .removeSurrounding("\"")
                    .removeSurrounding("'")
                    .replace("\\\\", "\\")
                val resolvedStoreFile = File(rawStoreFile)
                storeFile = if (resolvedStoreFile.isAbsolute) resolvedStoreFile else rootProject.file(rawStoreFile)
                storePassword = keystoreProperties.getValue("storePassword")
                keyAlias = keystoreProperties.getValue("keyAlias")
                keyPassword = keystoreProperties.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Compose BOM (main)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    testImplementation(libs.junit.junit)
    // Compose BOM also for androidTest and debug (so test/tooling artifacts get versions)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(platform(libs.androidx.compose.bom))

    // Compose UI set (bundle)
    implementation(libs.bundles.compose)

    // Preview tooling (debug only is common, but implementation also works)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // AndroidX platform libs
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Image Loading
    implementation(libs.coil.compose)

    // Features
    implementation(libs.zxing)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.material.icons.extended)

    // Android tests
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    // IMPORTANT: Use the alias you defined above (compose prefix), not the template one.
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // Compose test manifest (debug)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx) // If using coroutines
    ksp(libs.androidx.room.compiler)

    // optional - Test helpers
    // testImplementation("androidx.room:room-testing:$roomVersion")
    //androidTestImplementation("androidx.room:room-testing:$roomVersion")
}
