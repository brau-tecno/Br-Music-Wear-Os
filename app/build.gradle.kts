plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.brautecno.brmusic"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.brautecno.brmusic"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        // Solo los tres idiomas de la regla actual, sin traducciones de librerías.
        resourceConfigurations += listOf("es", "en", "de")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            // Ofuscación obligatoria para Play Store.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // GeckoView necesita extraer sus librerías nativas al instalar.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    // APK separado por arquitectura: sin esto el APK trae las librerías de Gecko
    // de todas las arquitecturas (~556 MB). Con splits, cada reloj recibe solo la suya.
    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86_64")
            isUniversalApk = false
        }
    }

    kotlin {
        jvmToolchain(17)
    }

    buildFeatures {
        compose = true
    }
}

dependencies {    // Versiones ya usadas por los proyectos Wear de este equipo.
    implementation("androidx.compose.runtime:runtime:1.10.0")
    implementation("androidx.compose.foundation:foundation:1.10.0")
    implementation("androidx.compose.ui:ui:1.10.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.10.0")
    implementation("androidx.wear.compose:compose-material3:1.6.0")
    implementation("androidx.wear.compose:compose-foundation:1.6.0")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    // Modo ambiente de Wear (pantalla encendida con criterio).
    implementation("androidx.wear:wear:1.3.0")

    // Reproducción de música local en segundo plano.
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")

    // Motor de navegador propio para el audio de YouTube (WebView no existe en Wear OS).
    // "omni" trae todas las arquitecturas; es la versión ya probada en Wear en este equipo.
    implementation("org.mozilla.geckoview:geckoview-omni:134.0.20250120135430")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling:1.10.0")
}

// GeckoView arrastra versiones de androidx que exigen AGP 9.1; el proyecto usa AGP 8.13.2
// (combinación validada con Android Studio), así que se fijan las versiones compatibles.
configurations.all {
    resolutionStrategy {
        force(
            "androidx.core:core-ktx:1.13.1",
            "androidx.core:core:1.13.1",
            "androidx.lifecycle:lifecycle-runtime-compose-android:2.9.4",
            "org.jetbrains.kotlin:kotlin-stdlib:2.2.10",
            "org.jetbrains.kotlin:kotlin-stdlib-jdk7:2.2.10",
            "org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.2.10",
        )
    }
}
