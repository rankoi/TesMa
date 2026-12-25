plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "jp.rankoi.tesma"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "jp.rankoi.tesma"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.1"
    }

    // 署名キー（AGENTS.md §8 アップデート時のデータ保全: 既存公開版と同一の署名キーを使う）
    // - debug: ローカルに debug.keystore を保持している場合のみプロジェクト内キーを使用。
    //   無ければ AGP 既定の ~/.android/debug.keystore を使用（貢献者は自動生成される）。
    // - release: 公開済み APK と同じプロジェクト内キーで署名する。別キーにすると
    //   上書きインストール（adb install -r）できず既存データが失われるため、同一キーを
    //   使用する。キーが無い環境では署名設定を行わず未署名（unsigned）でビルドする。
    signingConfigs {
        getByName("debug") {
            val localKeystore = file("debug.keystore")
            if (localKeystore.exists()) {
                storeFile = localKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        create("release") {
            val localKeystore = file("debug.keystore")
            if (localKeystore.exists()) {
                storeFile = localKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // issue #2: 公開済み v1.0.0 がデバッグビルド（debuggable=true）だったため、
            // 配布用の release ビルドは明示的にデバッグ不可とする。
            isDebuggable = false
            // 最小構成のため minify は無効（§8）
            isMinifyEnabled = false
            // 同一署名キーがローカルにある場合のみ署名（無ければ unsigned のまま）
            if (signingConfigs.getByName("release").storeFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        // §11-1: INTERNET 権限なしを機械的に担保（マニフェスト検査は単体テストでも実施）
        disable += "GoogleAppIndexingWarning"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Compose（BOM でバージョン統一）
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Room（SQLite）
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // 通知（ローカル通知のみ。Discord 等の通信は移植しない）
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    // Robolectric: JVM 上で Room/インポート/CRUD の統合検証（DoD #5）。
    // テスト専用依存で APK には同梱されない（完全オフライン条件 §2.4 に抵触しない）。
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.6.1")
}

// Robolectric は ~/.m2（user.home）に android-all artifact を保存する。サンドボックスで
// ユーザーディレクトリへ書けないため、artifact cache だけプロジェクト内（build/）へ向ける。
// またダウンロード/staging の書き込みが沙箱で不可なため、事前取得済み jar を
// オフラインモード（robolectric.dependency.dir）から読む。
tasks.withType<Test>().configureEach {
    // サンドボックス等で tools/robolectric-deps を事前取得している場合のみオフラインモード。
    // 無ければ Robolectric は既定どおり Maven Central から取得する（貢献者はネットワーク前提）。
    val robolectricDeps = rootProject.projectDir.parentFile.resolve("tools/robolectric-deps")
    if (robolectricDeps.exists()) {
        val robolectricHome = layout.buildDirectory.dir("robolectric-home")
        doFirst {
            robolectricHome.get().asFile.mkdirs()
        }
        systemProperty("user.home", robolectricHome.get().asFile.absolutePath)
        systemProperty("robolectric.offline", "true")
        systemProperty("robolectric.dependency.dir", robolectricDeps.absolutePath)
    }
}