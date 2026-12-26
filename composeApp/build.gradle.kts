import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.composeCompiler)
}

// İmzalama bilgileri depoda tutulmaz. CI'da GitHub Actions sırları ortam
// değişkeni olarak verilir; yerel sürüm derlemesi için Gradle özellikleri
// kullanılabilir: -POTS_KEYSTORE_FILE=... -POTS_STORE_PASSWORD=... vb.
val releaseKeystorePath: String? = listOfNotNull(
    providers.environmentVariable("OTS_KEYSTORE_FILE").orNull,
    providers.gradleProperty("OTS_KEYSTORE_FILE").orNull,
).map { it.trim() }
    .filter { it.isNotEmpty() }
    .map { rootProject.file(it) }
    .firstOrNull { it.isFile }
    ?.absolutePath

val releaseStorePassword: String? = providers.environmentVariable("OTS_STORE_PASSWORD").orNull
    ?: providers.gradleProperty("OTS_STORE_PASSWORD").orNull
val releaseKeyAlias: String? = providers.environmentVariable("OTS_KEY_ALIAS").orNull
    ?: providers.gradleProperty("OTS_KEY_ALIAS").orNull
val releaseKeyPassword: String? = providers.environmentVariable("OTS_KEY_PASSWORD").orNull
    ?: providers.gradleProperty("OTS_KEY_PASSWORD").orNull

val hasReleaseSigning: Boolean = releaseKeystorePath != null &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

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
        // giriş noktaları ise platforma özeldir (androidMain / desktopMain / wasmJsMain).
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
                // Dosya işlemleri (Android, masaüstü ve web'de ortak).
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
        versionCode = 18
        versionName = "1.0.17"
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDirs("src/androidMain/res")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    signingConfigs {
        // İmzalama anahtarı depoda tutulmaz; ortam değişkenleri ya da Gradle
        // özellikleri (-POTS_KEYSTORE_FILE=...) üzerinden verilir. CI'da GitHub
        // Actions sırları doldurulduğunda sürüm APK'sı bu anahtarla imzalanır.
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
        debug {
            // Varsayılan Android hata ayıklama anahtarı kullanılır.
        }
        release {
            // Play Store AAB'si için R8 küçültme ve kullanılmayan kaynakları atma.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Sürüm anahtarı tanımlıysa onunla imzalanır. Tanımlı değilse (ör.
            // fork/PR derlemesi) R8 APK'sı debug anahtarıyla imzalanır; CI bu
            // durumda GitHub Release yayınlamaz.
            signingConfig = signingConfigs.getByName(if (hasReleaseSigning) "release" else "debug")
        }
    }

    bundle {
        // Dil ve yoğunluk bölmelerini kapatma; tüm diller tek AAB içinde kalsın.
        language {
            enableSplit = false
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.example.proje.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "OTS"
            packageVersion = "1.0.17"
            description = "ÖTS – Ödev Takip Sistemi"
            vendor = "ÖTS"
        }
    }
}
