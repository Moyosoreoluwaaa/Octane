import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.ktorfit)
}

android {
    namespace = "com.octane"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.octane"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // ✅ FIX: Import Properties at the top of the file
        // Read from local.properties
        val properties = Properties()
        val localPropertiesFile = project.rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }

        buildConfigField("String", "ALCHEMY_KEY", "\"${properties.getProperty("ALCHEMY_API_KEY") ?: ""}\"")
        buildConfigField("String", "HELIUS_KEY", "\"${properties.getProperty("HELIUS_API_KEY") ?: ""}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.kotlin.get()
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            pickFirsts += "META-INF/LICENSE.md"
            pickFirsts += "META-INF/LICENSE-notice.md"
        }
    }
}

// OR if using KSP specifically (which you are):
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

sqldelight {
    databases {
        create("OctaneDatabase") {
            packageName.set("com.octane.db")
        }
    }
}

dependencies {

    implementation(libs.androidx.webkit)
// Core Android
    coreLibraryDesugaring(libs.android.desugarJdkLibs)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

// Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.compose.animation)
    implementation(libs.navigation.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

// Room Core and Kotlin Extensions
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx) // For Flow and Coroutines support
// Room Paging (Required for LimitOffsetPagingSource error)
    implementation(libs.androidx.room.paging)

// Room Compiler using KSP
    ksp(libs.androidx.room.compiler)

// Dependency Injection
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.koin.compose)

// Navigation
    implementation(libs.voyager.navigator)
    implementation(libs.voyager.screenmodel)
    implementation(libs.voyager.transitions)

// Networking & Serialization
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.serialization)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

// Ktorfit
    implementation(libs.ktorfit.lib)
    implementation(libs.ktor.client.logging)
    ksp(libs.ktorfit.ksp)
    implementation(libs.video.extraction.junkfood.library)
    implementation(libs.video.extraction.junkfood.ffmpeg)
    implementation(libs.network.okhttp)
    implementation(libs.download.manager.fetch2)
    implementation(libs.download.manager.fetch2okhttp)
    implementation(libs.parsing.jsoup)

// Utilities & Logging
    implementation(libs.napier)
    implementation(libs.androidx.biometric)

// Image Loading
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp) // ⭐ CRITICAL for OkHttp support
    implementation(libs.kamel.image)


// Database
    implementation(libs.sqldelight.android.driver)
    implementation(libs.sqldelight.coroutines.extensions)

// Immutable Collections
    implementation(libs.kotlinx.collections.immutable)

//  Timber for logging
    implementation(libs.timber)
    debugImplementation(libs.timber)

// Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

// Debug
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation(libs.androidx.ui.tooling.preview)

// AndroidX Additions
    implementation(libs.androidx.paging.compose)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.work.runtime.ktx)

// Firebase (Optional - comment out if not using Firebase)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging.ktx)
    implementation(libs.firebase.crashlytics.ktx)
    implementation(libs.firebase.remote.config.ktx)

// Security & Compliance
    implementation(libs.scottyab.rootbeer.lib)  // Now using correct JitPack coordinate
    implementation(libs.play.integrity)
    debugImplementation(libs.leakcanary.android)
    implementation(libs.androidx.security.crypto)

// Preferences Storage
    implementation(libs.androidx.datastore.preferences)

// Benchmarking
    androidTestImplementation(libs.androidx.benchmark.macro)

    // Solana SDK
    implementation(libs.sol4k)
//    implementation(libs.solana.kotlin)

    // Ed25519 Cryptography
    implementation(libs.eddsa)

    // BIP39 Mnemonic Generation
    implementation(libs.kotlin.bip39)

    // Base58 Encoding
    implementation(libs.bitcoinj.core)

    /* TEMPORARILY COMMENTED OUT - Dependencies with Repository Issues
     *
     * WalletConnect and Solana Mobile Wallet Adapter require additional setup:
     *
     * 1. WalletConnect: The 'android-core' artifact has transitive dependencies on:
     *    - Scarlet libraries (custom fork, may need JitPack or custom Maven repo)
     *    - Kethereum libraries (available on JitPack as com.github.komputing)
     *    - java-multibase (available on JitPack as com.github.multiformats)
     *
     * 2. Solana Mobile Wallet Adapter: Requires authentication to GitHub Packages
     *
     * To re-enable these:
     * A. For WalletConnect:
     *    - Verify the correct Maven repository for Scarlet libraries
     *    - Or implement WalletConnect integration manually using WebSockets
     *
     * B. For Solana Mobile Wallet Adapter:
     *    - Add GitHub token to gradle.properties:
     *      gpr.user=your_github_username
     *      gpr.key=your_github_personal_access_token
     *    - Or use alternative Solana SDK that doesn't require authentication
     *
     * Uncomment when ready:
     * implementation(libs.walletconnect.core)
     * implementation(libs.solana.mobile.wallet.adapter)
     */
}