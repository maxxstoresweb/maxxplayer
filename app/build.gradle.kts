plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
}

import java.util.Properties

android {
    namespace = "com.tvmaxx.pro"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tvmaxx.pro"
        minSdk = 21
        targetSdk = 34
        versionCode = 13
        versionName = "1.3.0 — Nexus V2 · Cloud Sync · Smart Routing"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            isMinifyEnabled = false
            // Para teste de peso imediato, podemos ativar se necessário, mas por padrão deixamos off por velocidade
            isShrinkResources = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = false
        }
    }

    // Sincronização e Incremento de Sprint (TV MAXX PRO)
    val sprintPropsFile = project.rootProject.file("sprint.properties")
    val sprintProps = Properties()
    if (sprintPropsFile.exists()) {
        sprintPropsFile.inputStream().use { sprintProps.load(it) }
    }
    val currentSprint = sprintProps.getProperty("sprint.version", "1").toInt()

    applicationVariants.all {
        // Extrai apenas o número "1.3.0" da string cheia de detalhes do versionName
        val variantVersion = versionName.split(" ").firstOrNull() ?: "1.3.0"
        
        outputs.all {
            val output = this as com.android.build.gradle.internal.api.ApkVariantOutputImpl
            val abi = output.getFilter("ABI") ?: "universal"
            
            outputFileName = if (abi == "armeabi-v7a") {
                "mplayer-a7-v${variantVersion}.apk"
            } else {
                // arm64-v8a ou outros caem no nome limpo universal
                "mplayer-v${variantVersion}.apk"
            }
        }
    }

    // Incrementa apenas uma vez por execução de build real (evita duplicidade em splits)
    val isBuildTask = project.gradle.startParameter.taskNames.any { it.contains("assemble") || it.contains("bundle") }
    if (isBuildTask && !project.extra.has("sprintIncremented")) {
        project.extra.set("sprintIncremented", true)
        sprintProps.setProperty("sprint.version", (currentSprint + 1).toString())
        sprintPropsFile.outputStream().use { sprintProps.store(it, "Sprint Auto-increment") }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Room (Banco de Dados Local para Histórico)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // WorkManager (Background Tasks & Sync)
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2023.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    
    // ExoPlayer (Media3)
    implementation("androidx.media3:media3-exoplayer:1.2.1")
    implementation("androidx.media3:media3-ui:1.2.1")
    implementation("androidx.media3:media3-common:1.2.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.2.1")
    
    // LibVLC (VLC Player Nativo - Hatinho Laranja)
    implementation("org.videolan.android:libvlc-all:3.6.0")
    
    // IjkPlayer (Bilibili Engine - FFmpeg Nativo)
    // As bibliotecas nativas (.so) estão em app/src/main/jniLibs/armeabi-v7a/
    // A API Java foi reimplementada localmente (sem Maven remoto)
    
    // UI - Leanback/Navigation focus management utils are custom in Compose but these are standard
    implementation("androidx.navigation:navigation-compose:2.7.6")

    // Retrofit & Networking
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Kodein (Dependency Injection)
    implementation("org.kodein.di:kodein-di-framework-android-x:7.21.0")

    // Coil (Image Loading)
    implementation("io.coil-kt:coil-compose:2.5.0")
    implementation("io.coil-kt:coil-svg:2.5.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.11.1")
    testImplementation("androidx.test:core:1.5.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation("org.mockito:mockito-core:5.5.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2023.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
