# TesMa

> 課題・小テストを管理する **完全オフライン** の Android アプリ。

TesMa は、課題・小テストの期限を管理するアプリです。もともとは Google
スプレッドシート + Google Apps Script + HTML で動いていたもの(非公開)を、**ネットワーク
通信を一切行わないネイティブ Android アプリ**（Kotlin + Jetpack Compose）へ
移植したものです。

## 特徴

- **完全オフライン** — `INTERNET` 権限を宣言しません。データは端末内
  （Room / SQLite）にのみ保存され、外部へ送信されることはありません。
- **課題・小テストの管理** — 登録・編集・完了／取消・削除。期限の昇順表示、
  期限バッジ（「あと N 日」「本日！」「期限切れ」）、教科ごとの色ストライプ。
- **教科名管理** — 教科の追加・名前／色の変更・削除（学年変更にも対応）。
- **ローカル通知** — 毎日（既定 07:00、変更可能）に期限リマインドを Android
  通知として一括配信。
- **ライトモード・縦向き固定**。

## スクリーンショット

<!-- 画像を docs/ などに置き、ここに埋め込みしてください。例:
     ![ホーム](docs/screenshot-home.png) -->
（準備中）

## 動作要件

- Android 8.0 以上（`minSdk 26`）
- ビルドには JDK 21 と Android SDK（`compileSdk 35`）が必要です。

## ビルド

```bash
cd android
# 初回のみ: Android SDK のパスを local.properties に指定する
#   sdk.dir=/path/to/android-sdk
./gradlew :app:assembleDebug        # Windows は .\gradlew.bat
```

開発用のデバッグビルド（APK）は `android/app/build/outputs/apk/debug/app-debug.apk`
に生成されます。**配布用には使わず**、リリースビルドを使用してください。

リリースビルド（配布用・デバッグ不可）:

```bash
cd android
./gradlew :app:assembleRelease
```

配布用 APK は `android/app/build/outputs/apk/release/app-release.apk` に生成されます。
リリースビルドは既存の公開版と同一の署名キー（`android/app/debug.keystore`。リポジトリには
含めません）で署名されます。キーが無い環境では未署名の
`android/app/build/outputs/apk/release/app-release-unsigned.apk` が生成されます。

テストの実行:

```bash
./gradlew :app:testDebugUnitTest
```

## APK の入手

このリポジトリにはビルド成果物（APK）を**含めません**。リリースビルドは
**GitHub Releases** でのみ配布します。

## データとプライバシー

- 入力したデータはすべて端末内（Room `tesma.db` / SharedPreferences）に保存されます。
- クラウドへの送信・同期は一切ありません。
- アプリをアップデートしても登録データは保持されます（`applicationId` 不変・
  同一署名キーでの上書きインストール）。

## ライセンス

本プロジェクトは **Apache License 2.0** の下で公開されます。詳細は
[LICENSE](LICENSE) をご覧ください。

© 2026 rankoi

### 第三者の素材・ライブラリ

| 素材 | ライセンス | 出典 |
|---|---|---|
| Plus Jakarta Sans（フォント） | SIL Open Font License 1.1 | [OFL 本文](android/app/src/main/assets/OFL-PlusJakartaSans.txt) |
| Material Symbols Outlined（アイコン） | Apache License 2.0 | [google/material-design-icons](https://github.com/google/material-design-icons) |
| AndroidX / Compose / Room / WorkManager ほか | Apache License 2.0 | 各ライブラリ |

詳細は [NOTICE](NOTICE) を参照してください。
