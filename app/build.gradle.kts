plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

val buildRunNumber =
  providers.gradleProperty("buildRunNumber").orNull?.toIntOrNull()
    ?: providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toIntOrNull()
    ?: 1

// Shared release key (same keystore as VoltChime). Locally the values come from the user-level
// Gradle properties in GRADLE_USER_HOME/gradle.properties; in CI they come from repository
// secrets passed as environment variables. Never put the keystore or passwords in this repo.
val releaseKeystorePath: String? =
  providers.gradleProperty("VOLTCHIME_KEYSTORE_PATH").orNull
    ?: providers.environmentVariable("VOLTCHIME_KEYSTORE_PATH").orNull
val releaseStorePassword: String? =
  providers.gradleProperty("VOLTCHIME_STORE_PASSWORD").orNull
    ?: providers.environmentVariable("VOLTCHIME_STORE_PASSWORD").orNull
val releaseKeyPassword: String? =
  providers.gradleProperty("VOLTCHIME_KEY_PASSWORD").orNull
    ?: providers.environmentVariable("VOLTCHIME_KEY_PASSWORD").orNull
    ?: releaseStorePassword
val releaseKeyAlias: String =
  providers.gradleProperty("VOLTCHIME_KEY_ALIAS").orNull
    ?: providers.environmentVariable("VOLTCHIME_KEY_ALIAS").orNull
    ?: "upload"
val hasReleaseSigning = !releaseKeystorePath.isNullOrBlank() && !releaseStorePassword.isNullOrBlank()

android {
  namespace = "gay.fatty.skmedia"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "gay.fatty.skmedia"
    minSdk = 26
    targetSdk = 36
    versionCode = buildRunNumber
    versionName = "1.0.$buildRunNumber"
  }

  signingConfigs {
    if (hasReleaseSigning) {
      create("release") {
        storeFile = file(releaseKeystorePath!!)
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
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
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.coil.compose)
  implementation(libs.coil.video)
  implementation(libs.coil.gif)
  testImplementation(libs.junit)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
