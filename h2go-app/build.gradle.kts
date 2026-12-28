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

import com.mikepenz.aboutlibraries.plugin.DuplicateMode
import com.mikepenz.aboutlibraries.plugin.DuplicateRule
import com.mikepenz.aboutlibraries.plugin.StrictMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.about.libraries)
    alias(libs.plugins.jetbrains.kotlin.compose.compiler)
    alias(libs.plugins.jetbrains.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Play Store needs versionCode to climb on every upload. The publish workflow computes it from its run
// counter and hands it over via ci.version.code; off-CI builds stay at the minimum 1, so a stray
// dev-machine bundle cannot duplicate or regress a published code.
val versionCodeValue = (findProperty("ci.version.code") as? String)
    ?.toIntOrNull()
    ?.coerceAtLeast(1)
    ?: 1

// Offline mode downloads no SPDX text: license_config/licenses vendors the texts of the allowed licenses.
// A dependency bringing a license outside the allow-list fails the build instead of shipping unreviewed.
aboutLibraries {
    collect {
        configPath = file("$rootDir/license_config")
        offlineMode = true
        fetchRemoteLicense = true
        fetchRemoteFunding = false
        includePlatform = false
    }
    library {
        duplicationMode = DuplicateMode.MERGE
        duplicationRule = DuplicateRule.SIMPLE
    }
    license {
        strictMode = StrictMode.FAIL
        allowedLicenses.addAll(
            "Apache-2.0",
            "MIT",
            "BSD-3-Clause",
            "Android Software Development Kit License",
            "ASDKL",
            "Go License",
            "Play Integrity API Terms of Service",
            "Play Core Software Development Kit Terms of Service",
        )
    }
}

android {
    namespace = "net.opatry.h2go"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "net.opatry.h2go"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = versionCodeValue
        versionName = libs.versions.h2go.get()

        androidResources.localeFilters += listOf("en", "fr")


        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("dev") {
            storeFile = file("dev.keystore")
            storePassword = "devdev"
            keyAlias = "dev"
            keyPassword = "devdev"
        }
        create("store") {
            val keystoreFilePath = findProperty("playstore.keystore.file") as? String
            storeFile = keystoreFilePath?.let(::file)
            storePassword = findProperty("playstore.keystore.password") as? String
            keyAlias = "h2go_android"
            keyPassword = findProperty("playstore.keystore.key_password") as? String
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            isDebuggable = true

            signingConfig = signingConfigs.getByName("dev")
        }
        getByName("release") {
            // we allow dev signing config in release build when not in CI to allow release builds on dev machine
            val ciBuild = (findProperty("ci") as? String).toBoolean()
            signingConfig = if (signingConfigs.getByName("store").storeFile == null && !ciBuild) {
                signingConfigs.getByName("dev")
            } else {
                signingConfigs.getByName("store")
            }

            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles("proguard-rules.pro")
        }
    }

    // AboutLibrariesCore is built for Java 21: the JVM tests run on 21, while the app keeps emitting Java 17 bytecode
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        jvmToolchain(21)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        // the Glance test environment builds an Android Bundle, whose stub throws by default in JVM tests
        unitTests.isReturnDefaultValues = true
    }

    room {
        schemaDirectory("$projectDir/schemas")
    }
}

dependencies {
    constraints {
        implementation(libs.androidx.concurrent.futures) {
            because("androidx.compose.ui:ui-test-junit4 needs 1.2.0; the androidTest classpath must match the runtime one")
        }
    }

    testRuntimeOnly(libs.junit.platform.launcher)
    implementation(projects.designSystem)
    implementation(projects.lucideIcons)
    implementation(projects.preferences)
    implementation(projects.diagnostics)
    implementation(projects.onboarding)
    implementation(projects.tracking)
    implementation(projects.settings)
    implementation(projects.sync)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.koin.androidx.compose)

    implementation(libs.kotlinx.coroutines.android) {
        because("requires Dispatchers.Main & co at runtime for Android")
        // java.lang.IllegalStateException: Module with the Main dispatcher is missing. Add dependency providing the Main dispatcher, e.g. 'kotlinx-coroutines-android' and ensure it has the same version as 'kotlinx-coroutines-core'
        // see also https://github.com/JetBrains/compose-jb/releases/tag/v1.1.1
    }

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.androidx.startup)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)

    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.kotlinx.serialization)
    implementation(libs.about.libraries.core)

    implementation(libs.androidx.room.runtime)

    // release only: debug builds log to Logcat and never send reports
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.google.identity.googleid)
    implementation(libs.google.play.app.update)
    implementation(libs.google.play.review)
    implementation(libs.kotlinx.coroutines.play.services)
    releaseImplementation(libs.firebase.crashlytics)
    releaseImplementation(libs.firebase.analytics)

    ksp(libs.androidx.room.compiler)

    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.ui.tooling.preview.android)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(projects.androidTestUtil)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)

    androidTestImplementation(libs.junit4)
    androidTestImplementation(libs.assertj.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(projects.testUtil)
    testImplementation(testFixtures(projects.sync))
    testImplementation(libs.junit)
    testImplementation(libs.assertj.core)
    testImplementation(libs.androidx.glance.appwidget.testing)
    testImplementation(libs.koin.test)
    testImplementation(libs.androidx.sqlite.bundled.jvm)
    testImplementation(libs.androidx.room.runtime.jvm)
    testRuntimeOnly(libs.androidx.sqlite.jvm)
}

// The Android variant of AboutLibrariesCore parses with org.json, which is a stub in JVM unit tests.
// The JVM variant parses the same blob with kotlinx.serialization, so unit tests use it: the app keeps the Android one.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("com.mikepenz:aboutlibraries-core-android"))
            .using(module("com.mikepenz:aboutlibraries-core-jvm:${libs.versions.about.libraries.get()}"))
    }
}
