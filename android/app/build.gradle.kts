import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 测试包编号：默认 test-1，可用 -PfrostuneTestBuild=2 生成 test-2，避免与旧测试包同名同版本。
val frostuneTestBuild: String = providers.gradleProperty("frostuneTestBuild").orElse("1").get()

// release 签名配置放在不入库的 android/keystore.properties（storeFile / storePassword / keyAlias / keyPassword）。
// 没有该文件时仍回退到 debug 签名，方便普通开发构建；正式发行前请确认 release 使用了正式 keystore。
val releaseKeystoreFile = rootProject.file("keystore.properties")
val releaseKeystore = Properties().apply {
    if (releaseKeystoreFile.exists()) {
        releaseKeystoreFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.echomusic.android"
    compileSdk = 35

    defaultConfig {
        // 应用名称已改为 Frostune：安装包 / 应用商店身份使用新包名。
        // namespace 仍保持旧代码命名空间，避免无意义地改动全部 Kotlin 包路径；
        // 历史版本（版本时间线 / 旧版体验包）仍按旧的 com.echomusic.android 处理。
        applicationId = "com.frostune.android"
        minSdk = 24
        targetSdk = 35
        // 2.2.0 正式版；update.json 仍停留在桥接版，update-next.json 由发版时更新。
        versionCode = 35
        versionName = "2.2.0"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (releaseKeystoreFile.exists()) {
            create("release") {
                storeFile = file(releaseKeystore.getProperty("storeFile"))
                storePassword = releaseKeystore.getProperty("storePassword")
                keyAlias = releaseKeystore.getProperty("keyAlias")
                keyPassword = releaseKeystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-test-$frostuneTestBuild"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (releaseKeystoreFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    lint {
        // AGP 8.7.3 自带的 lint 在 Kotlin 2.2 元数据上跑这个检测器会内部崩溃
        // （IncompatibleClassChangeError: NonNullableMutableLiveDataDetector），
        // 本工程不使用 LiveData，关掉这一条即可让 lintVitalRelease 正常跑完。
        disable += "NullSafeMutableLiveData"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.11.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.github.kyant0:backdrop:1.0.0")
    // 体验过去版本：本地改包名后重新签 APK（com.android.apksig 是纯 Java 库，无额外依赖）
    implementation("com.android.tools.build:apksig:8.7.3")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("androidx.media3:media3-exoplayer:1.5.0")
    implementation("androidx.media3:media3-session:1.5.0")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
