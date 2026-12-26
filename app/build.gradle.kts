plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
// Android test APK build configuration; no Play Store release.
android {
    namespace = "com.bhaphmomo.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.bhaphmomo.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.1"
        buildConfigField("String", "SUPABASE_URL", "\"https://jfospjrsycaobfzwmiaf.supabase.co\"")
        buildConfigField("String", "SUPABASE_KEY", "\"sb_publishable__E6N_LFuz88b1lysaY99uQ_-c719liA\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
