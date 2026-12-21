/*
 * Copyright (c) 2025 Olivier Patry
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the "Software"),
 * to deal in the Software without restriction, including without limitation
 * the rights to use, copy, modify, merge, publish, distribute, sublicense,
 * and/or sell copies of the Software, and to permit persons to whom the Software
 * is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
 * OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY
 * CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
 * TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE
 * OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.jetbrains.kotlin.compose.compiler)
    alias(libs.plugins.jetbrains.kotlin.serialization)
//    alias(libs.plugins.jetbrains.compose)
}

android {
    namespace = "net.opatry.h2go.settings"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    kotlin {
        jvmToolchain(17)
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            pickFirsts += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }
}

dependencies {
    testRuntimeOnly(libs.junit.platform.launcher)
    implementation(projects.designSystem)
    implementation(projects.preferences)
    implementation(projects.diagnostics)
    implementation(projects.tracking)
    implementation(projects.lucideIcons)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview.android)
    implementation(libs.androidx.compose.material3)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(projects.testUtil)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.assertj.core)
    testImplementation(libs.koin.test)

    androidTestImplementation(libs.assertj.core)
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("org.jetbrains.compose.ui:ui-test:1.8.1")
    androidTestImplementation("org.jetbrains.compose.ui:ui-test-junit4:1.8.1")
    androidTestImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

//    testImplementation(compose.ui)
//    @OptIn(ExperimentalComposeLibrary::class)
//    testImplementation(compose.uiTest)
//    testImplementation(compose.desktop.uiTestJUnit4)
//    testImplementation(compose.desktop.currentOs)
    testImplementation("org.jetbrains.compose.ui:ui:1.8.1")
    testImplementation("org.jetbrains.compose.ui:ui-test:1.8.1")
    testImplementation("org.jetbrains.compose.ui:ui-test-junit4:1.8.1")
    testImplementation("org.jetbrains.compose.desktop:desktop-jvm-macos-arm64:1.8.1")
}
//configurations {
//    testImplementation {
//        exclude(group = "androidx.compose.ui")
//        exclude(group = "androidx.compose.ui", module = "ui-test-junit4")
//        exclude(group = "androidx.compose.ui", module = "ui-test")
//    }
//}

//kotlin {
//    jvm()
//
//    jvmToolchain(17)
//
//    sourceSets {
//        commonTest.dependencies {
//            @OptIn(ExperimentalComposeLibrary::class)
//            implementation(compose.uiTest)
//        }
//
//        jvmTest.dependencies {
//            implementation(compose.desktop.currentOs)
//        }
//    }
//}
//compose {
//    desktop {
//        application {
//            // not packaging an app, but this enables desktop artifacts resolution
//        }
//    }
//}