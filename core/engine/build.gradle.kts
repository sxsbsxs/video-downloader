plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.sxsbsxs.videodownloader.engine"
    compileSdk = 36
    defaultConfig {
        minSdk = 24
    }
}

dependencies {
    implementation(project(":app")) // 实际应避免反向引用，此处为过渡，后续彻底解耦
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation("io.ktor:ktor-server-core:2.3.12")
    implementation("io.ktor:ktor-server-netty:2.3.12")
    implementation("io.ktor:ktor-server-status-pages:2.3.12")
    // JS Runtime Engine
    implementation("com.github.quickjs-android:quickjs-android:0.2.0")

}
