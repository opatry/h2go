plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "net.opatry.h2go.sync"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    testFixtures {
        enable = true
    }

    kotlin {
        jvmToolchain(17)
    }
}

dependencies {
    testRuntimeOnly(libs.junit.platform.launcher)
    // the sync models use the dates and the preferences of the other modules
    api(libs.kotlinx.datetime)
    api(projects.preferences)
    implementation(libs.kotlinx.coroutines.core)

    testFixturesImplementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.assertj.core)
}
