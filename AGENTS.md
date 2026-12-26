# AGENTS.md

## プロジェクト構成

- `android_app/`: Android アプリ本体 (Kotlin + Jetpack Compose, パッケージ名 `com.veruxen.passman.app`)

## ビルド環境

- Android SDK: `/home/ubuntu/android` (`ANDROID_HOME` 設定済み, platform android-37.2 / build-tools 37.0.0)
- JDK: `/home/ubuntu/jdk21` (`JAVA_HOME` 設定済み)
- ビルド: `cd android_app && ./gradlew assembleDebug`
- AGP 9 の組み込み Kotlin を使用. `org.jetbrains.kotlin.android` は適用しない (compose-compiler プラグインのバージョンで Kotlin も決まる)
- compileSdk はマイナー API レベル DSL: `compileSdk { version = release(37) { minorApiLevel = 2 } }`
- SQLCipher: `net.zetetic:sqlcipher-android` のクラスは `net.zetetic.database.sqlcipher.*` (例: `SupportOpenHelperFactory`)

## 実機デバッグ (検証手順)

この環境のコンテナには adb がなく, 実機はユーザーの Windows PC に USB 接続されている. 以下の手順で PC 側の adb.exe 経由で検証する.

### 接続

```bash
ssh -i ~/.ssh/private.wsl.host.key -p 49923 me@192.168.2.4   # Windows PC へ SSH (WSL ホスト)
# PC 側の adb は /mnt/c/Users/me/Documents/adb/adb.exe
```

### ビルドからインストールまで

```bash
./gradlew :app:assembleDebug
scp -i ~/.ssh/private.wsl.host.key -P 49923 \
  app/build/outputs/apk/debug/app-debug.apk \
  me@192.168.2.4:/mnt/c/Users/me/Downloads/app-debug.apk
ssh -i ~/.ssh/private.wsl.host.key -p 49923 me@192.168.2.4 \
  '/mnt/c/Users/me/Documents/adb/adb.exe install -r "C:\\Users\\me\\Downloads\\app-debug.apk"'
```

- `INSTALL_FAILED_UPDATE_INCOMPATIBLE` が出たら署名が違う (WSL 側と Windows 側で debug.keystore が別). `adb.exe uninstall com.veruxen.passman.app` してから install し直す

### 画面の確認 (スクリーンショットベースで検証する)

```bash
ssh -i ~/.ssh/private.wsl.host.key -p 49923 me@192.168.2.4 \
  '/mnt/c/Users/me/Documents/adb/adb.exe shell am force-stop com.veruxen.passman.app; \
   /mnt/c/Users/me/Documents/adb/adb.exe shell am start -n com.veruxen.passman.app/.MainActivity; \
   sleep 2; \
   /mnt/c/Users/me/Documents/adb/adb.exe exec-out screencap -p > /tmp/s.png'
scp -i ~/.ssh/private.wsl.host.key -P 49923 me@192.168.2.4:/tmp/s.png /tmp/s.png
# /tmp/s.png を画像として read して目視確認
```

### タップやスワイプ

```bash
adb.exe shell input tap X Y                # タップ (画面は 1096x2560)
adb.exe shell input swipe X1 Y1 X2 Y2 300  # スワイプ (最後はミリ秒)
adb.exe shell "cmd uimode night yes"       # ダークモード強制 (戻す: no)
adb.exe shell uiautomator dump /sdcard/ui.xml  # 必要なら view 階層 (bounds 確認用)
```

- セルのタップ座標はスクリーンショットの表示位置から計算する. 画像は縮小表示されるため実座標に換算すること
- ドラッグ中の見た目 (ちらつきなど) は, swipe 実行直後に複数枚 screencap を連打して中間フレームを取ると確認できる

### 検証できない操作

- `input` 注入では "長押ししたままドラッグ" が再現できない (ホールドしながらの移動イベントを送れない). 日付範囲選択のようなホールド+ドラッグ系ジェスチャーは実機検証不可なので, ユーザーに指での確認を依頼すること
- アニメーションの中間描画は screencap 連打でおおよそ追えるが, 完全な動作品質はユーザー確認に委ねる

## マークダウン記述ルール

- `。` は使わず `. ` を使う (後ろに空白)
- `「」` は使わず `""` を使う (前後に空白)
- `・` は使わず `や` や `または` などで表現
- 全角の `（）` は使わず半角の `()` を使う
- `**` 太字は基本使用しない
