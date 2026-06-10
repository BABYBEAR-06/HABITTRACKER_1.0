plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.PUCE.habittracker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.PUCE.habittracker"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // ⚠️  Mueve tu API Key a local.properties y referénciala así:
        // En local.properties:  GEMINI_API_KEY=AIza...tukey
        // Luego descomenta la línea de abajo y borra la hardcodeada
        // buildConfigField("String", "GEMINI_API_KEY", "\"${project.findProperty("GEMINI_API_KEY")}\"")

        // 🔴 TEMPORAL — reemplazar antes de subir a git o entregar
        buildConfigField("String", "GEMINI_API_KEY", "\"TU_API_KEY_AQUI\"")
        buildConfigField("String", "GEMINI_BASE_URL", "\"https://generativelanguage.googleapis.com/\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {

    // ── Core AndroidX ─────────────────────────────────────────────────────────
    implementation(libs.appcompat)
    implementation(libs.material)                    // Material Design 3
    implementation(libs.constraintlayout)
    implementation(libs.activity.ktx)                // Activity KTX

    // ── Navigation Component ──────────────────────────────────────────────────
    // Unificado en una sola versión (tenías dos versiones distintas antes)
    implementation("androidx.navigation:navigation-fragment:2.7.7")
    implementation("androidx.navigation:navigation-ui:2.7.7")

    // ── ViewModel + LiveData ──────────────────────────────────────────────────
    // Unificado — antes tenías 2.9.0 y 2.7.0 duplicadas, eso causa conflicto
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime:2.7.0")

    // ── Firebase ──────────────────────────────────────────────────────────────
    implementation(platform("com.google.firebase:firebase-bom:33.13.0"))
    implementation("com.google.firebase:firebase-auth")       // Auth (sin versión — BOM la gestiona)
    implementation("com.google.firebase:firebase-firestore")  // Firestore

    // ── Google Sign-In ────────────────────────────────────────────────────────
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // ── Retrofit + Gson (API Gemini) ──────────────────────────────────────────
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // ── Room (base de datos local) ────────────────────────────────────────────
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")  // Java → annotationProcessor ✓

    // ── MPAndroidChart (gráficos) ─────────────────────────────────────────────
    // Requiere el repositorio JitPack en settings.gradle
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // ── Multimedia ────────────────────────────────────────────────────────────
    implementation("androidx.media3:media3-exoplayer:1.6.1")
    implementation("androidx.media3:media3-ui:1.6.1")

    implementation("com.facebook.shimmer:shimmer:0.5.0")
    // ── Imágenes ──────────────────────────────────────────────────────────────
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0") // Necesario en Java

    // ── WorkManager (notificaciones programadas) ──────────────────────────────
    implementation("androidx.work:work-runtime:2.10.1")

    // ── RecyclerView ──────────────────────────────────────────────────────────
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // ── Testing ───────────────────────────────────────────────────────────────
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}