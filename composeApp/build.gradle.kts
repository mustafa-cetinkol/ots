import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        // Tüm uygulama kodu (veri, servisler, arayüz) ortak `commonMain` içindedir.
        // JVM'e özgü yardımcılar (OkHttp, SecureRandom) `jvmCommonMain` içinde
        // Android ve masaüstü tarafından paylaşılır; bildirim, fotoğraf seçici ve
        // giriş noktaları ise platforma özeldir (androidMain / desktopMain / iosMain).
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.datetime)
                // Dosya işlemleri (Android, masaüstü ve iOS'ta ortak).
                implementation(libs.okio)
                // QR kod üretme: saf Kotlin, tüm platformlarda ortak.
                implementation(libs.qrcode.kotlin)
            }
        }
        val jvmCommonMain by creating {
            dependsOn(commonMain)
            dependencies {
                implementation(libs.okhttp)
                // Masaüstü/Android görselden QR çözme.
                implementation(libs.zxing.core)
            }
        }
        val androidMain by getting {
            dependsOn(jvmCommonMain)
            dependencies {
                implementation(libs.androidx.activity.compose)
                implementation(libs.androidx.core.ktx)
                implementation(libs.kotlinx.coroutines.android)
                // Fotoğraftaki yazıyı ödeve aktarma (OCR). Play Hizmetleri üzerinden
                // model indirir; APK boyutunu şişirmez.
                implementation(libs.mlkit.text.recognition)
                // Eşleşme QR kodunu kamera ile okutmak için hazır tarama ekranı.
                implementation(libs.zxing.android.embedded)
            }
        }
        val desktopMain by getting {
            dependsOn(jvmCommonMain)
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
        val iosMain = maybeCreate("iosMain")
        iosMain.dependsOn(commonMain)
        iosMain.dependencies {
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.darwin)
        }
        listOf("iosX64Main", "iosArm64Main", "iosSimulatorArm64Main").forEach { name ->
            maybeCreate(name).dependsOn(iosMain)
        }
        val wasmJsMain by getting {
            dependsOn(commonMain)
            dependencies {
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.js)
                implementation(libs.kotlinx.browser)
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}

android {
    namespace = "com.example.proje"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.proje"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 19
        versionName = "1.0.18"
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")

    compileOptions {
        // java.time API'si eski Android sürümlerinde de çalışsın diye.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    signingConfigs {
        // Güncelleme APK'larının mevcut kurulumun üzerine kurulabilmesi için
        // tüm debug/CI derlemeleri sabit bir anahtarla imzalanır. Bu anahtar
        // yalnızca herkese açık debug güncellemeleri içindir; mağaza sürümü
        // için ayrı bir imzalama anahtarı kullanılmalıdır.
        create("otsUpdate") {
            storeFile = rootProject.file("signing/ots-ci-update.jks")
            storePassword = "ots-ci-update"
            keyAlias = "ots-ci"
            keyPassword = "ots-ci-update"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("otsUpdate")
        }
        release {
            // Play Store AAB'si için R8 küçültme ve kullanılmayan kaynakları atma.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Yerel/CI imzası; Play Store yüklemesi için ayrı yükleme anahtarı kullanılmalıdır.
            signingConfig = signingConfigs.getByName("otsUpdate")
        }
    }

    bundle {
        // Dil ve yoğunluk bölmelerini kapatma; tüm diller tek AAB içinde kalsın.
        language {
            enableSplit = false
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
}

compose.desktop {
    application {
        mainClass = "com.example.proje.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "OTS"
            packageVersion = "1.0.18"
            description = "ÖTS – Ödev Takip Sistemi"
            vendor = "ÖTS"
        }
    }
}
