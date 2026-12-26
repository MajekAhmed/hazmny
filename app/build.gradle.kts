plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
}

android {
    namespace = "com.majek.hazmny"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.majek.hazmny"
        minSdk = 26
        targetSdk = 36
        // خط الإصدار 1.0.0: يُرفع فقط عند قطع إصدار بقرار المالك، لا مع كل شاشة.
        // First build that can reach Google Play, and the first one under the release
        // key. The name continues his own numbering (his 1.2 app was the React Native one),
        // and the code starts at 10 so the intermediate test builds never have to be reused.
        // 1.3.1 هو أول بناء يروح Google Play. الكود اتزوّد عشان النسخة اللي على تليفونه
        // (10) تتحدّث في مكانها من المتجر بدل ما تتحمّل من الأول.
        // 13: Google Play refuses an upload below targetSdk 36 from this release on,
        // so the same 1.3.2 went out with a higher code and the API 36 target.
        // 14: الأونبوردنج ونموذج الشهر الجديد (1.4.0).
        // 17: 1.6.0 — الأظرف من جوه إعداد الشهر، يوم القبض أي يوم، وإشعار يوم القبض.
        // 18: 1.7.0 — شارة الأظرف الجديدة (شريط على الحرف + كبسولة، ٨٠٪)، تسوية الظرف
        // (مخطط ١٤)، ترحيل الفايض، تاريخ الحركة، الآلة الحاسبة، مقارنة الشهر، وزرار الودجت.
        // 19: 1.7.0 — الكروت: الالتزام على الكارت، تذكير أول الشهر، وصفحة التزامات الشهر.
        // 18 كان 1.6.1 المرفوع على جوجل بلاي، فمينفعش يتكرر.
        // 20: 1.7.1 — الشهر بيتحسب من التاريخ مش بيتجمّع، والزرار مابيعملش شهر مرتين.
        versionCode = 20
        versionName = "1.7.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // The release key never lives in the repository. CI writes it from a secret and points
    // HAZMNY_KEYSTORE at it; a local build without those variables signs with the debug key
    // instead, so nothing fails for someone who only wants to run the app.
    val releaseKeystore = System.getenv("HAZMNY_KEYSTORE")
    val releaseStorePassword = System.getenv("HAZMNY_STORE_PASSWORD")
    val releaseKeyAlias = System.getenv("HAZMNY_KEY_ALIAS") ?: "hazmny"
    val releaseKeyPassword = System.getenv("HAZMNY_KEY_PASSWORD") ?: releaseStorePassword
    val hasReleaseKey = releaseKeystore != null && releaseStorePassword != null &&
        releaseKeyPassword != null && file(releaseKeystore).exists()

    // Google Play signs what it ships with the app-signing key (his own key, uploaded once to
    // Play). The bundle we upload is signed with a separate upload key, so the key that can
    // authorise an upload is not the key that signs the installed app. -PplayBundle switches
    // bundleRelease to the upload key; assembleRelease keeps the app key, which is the APK
    // that updates his phone in place.
    val uploadKeystore = System.getenv("HAZMNY_UPLOAD_KEYSTORE")
    val uploadStorePassword = System.getenv("HAZMNY_UPLOAD_STORE_PASSWORD")
    val uploadKeyAlias = System.getenv("HAZMNY_UPLOAD_KEY_ALIAS") ?: "upload"
    val uploadKeyPassword = System.getenv("HAZMNY_UPLOAD_KEY_PASSWORD") ?: uploadStorePassword
    val hasUploadKey = uploadKeystore != null && uploadStorePassword != null &&
        uploadKeyPassword != null && file(uploadKeystore).exists()
    val playBundle = project.hasProperty("playBundle") && hasUploadKey

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = file(releaseKeystore!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
        if (hasUploadKey) {
            create("upload") {
                storeFile = file(uploadKeystore!!)
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        // The debug build installs beside the React Native app he uses daily, which
        // already owns com.majek.hazmny. Only the debug identity gets a suffix; the
        // release applicationId stays his package, unchanged.
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = when {
                playBundle -> signingConfigs.getByName("upload")
                hasReleaseKey -> signingConfigs.getByName("release")
                else -> signingConfigs.getByName("debug")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // minSdk is 26, so java.time is available without desugaring.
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
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE}"
        }
    }

    lint {
        // Failures are reported in CI logs but must not stop local builds.
        abortOnError = false
        checkReleaseBuilds = false
    }

    // The exported schemas go on the unit-test classpath so a test can rebuild any
    // historical version of the database and migrate it forward.
    sourceSets.getByName("test") {
        resources.srcDir("$projectDir/schemas")
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            // Robolectric needs the merged resources to render Compose off-device.
            isIncludeAndroidResources = true
        }
        // Robolectric + Compose rendering needs more heap than the JVM default.
        unitTests.all {
            it.maxHeapSize = "640m"
        }
    }
}

// Room: keep the exported schema in version control so migrations are reviewable.
kapt {
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")

    // Compose (BOM keeps every Compose artifact on the same version)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Room (offline-first storage)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    kapt(libs.androidx.room.compiler)

    // Lifecycle / ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Unit tests
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.androidx.arch.core.testing)
    // Off-device Compose rendering for screenshots (free, open source, test scope only).
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    // Instrumented tests
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Drives the system file picker in the import test: the picker is not our UI.
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Screenshot tests write PNGs into build/screenshots when they run.
tasks.withType<Test>().configureEach {
    systemProperty("roborazzi.test.record", "true")
}

// Arabic resource/comment text must never depend on the machine's default charset.
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}
