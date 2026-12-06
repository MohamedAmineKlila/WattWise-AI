import java.util.Properties

// WattWise AI - app module (PURE JAVA, like the course labs)
//
// Stack:
//   - Java 17 source code
//   - XML layouts + Activities (no Jetpack Compose)
//   - SQLiteOpenHelper for the database (LAB5 practice)
//   - ML Kit text recognition for the label / bill OCR
//   - JUnit for the calculation unit tests

plugins {
    id("com.android.application")
}

// Read AI_API_KEY from local.properties (git-ignored) so no key is hardcoded.
val localProps = Properties()
val localPropsFile = rootProject.file("local.properties")
if (localPropsFile.exists()) {
    localProps.load(localPropsFile.inputStream())
}
val aiKey = localProps.getProperty("AI_API_KEY", "")

android {
    namespace = "com.wattwise.ai"
    compileSdk = 37

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.wattwise.ai"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "AI_API_KEY", "\"$aiKey\"")
    }

    buildTypes {
        release {
            // Keep minify disabled: simpler for a student project, the app is small.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.core:core:1.19.1")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("com.google.android.material:material:1.12.0")

    // ML Kit text recognition (OCR, works offline) - used by the scanner
    // and by the electricity bill analysis.
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // WorkManager: reliable background scheduling for reminders and tips.
    implementation("androidx.work:work-runtime:2.10.0")

    // Unit tests (plain JVM tests for our calculation logic)
    testImplementation("junit:junit:4.13.2")
}
