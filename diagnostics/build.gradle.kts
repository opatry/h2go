plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.junit)
    testImplementation(libs.assertj.core)
}
