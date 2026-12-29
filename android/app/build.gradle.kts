plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val musicAssetsDir = layout.buildDirectory.dir("generated/assets/music")
val syncMusicAssets by tasks.registering(Sync::class) {
    val webDir = rootProject.layout.projectDirectory.dir("../Music_player")
    into(musicAssetsDir)
    from(webDir.dir("songs")) {
        include("*.mp3", "*.m4a")
        into("songs")
    }
    from(webDir.dir("covers")) {
        include(
            "mileyCyrus.jpeg",
            "image-2.jpeg",
            "mantamugdha.jpg",
            "image-4.jpg",
            "image-5.png",
            "image-6.jpg",
            "image-7.jpg",
            "image-8.jpg",
            "image-9.jpeg",
            "image-10.jpg",
            "image-11.jpeg",
        )
        into("covers")
    }
    from(webDir.file("background.png"))
    from(webDir.file("images.png"))
}

android {
    namespace = "com.dikshyapaudel.msplayer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dikshyapaudel.msplayer"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        // Keep audio files uncompressed so AssetFileDescriptor / MediaMetadataRetriever work directly.
        noCompress += listOf("mp3", "m4a")
    }

    sourceSets {
        getByName("main") {
            assets.srcDir(musicAssetsDir)
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.named("preBuild") {
    dependsOn(syncMusicAssets)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
