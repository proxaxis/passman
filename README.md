# passman

Google Drive 上に置いた SQLite データストアを読み書きする、Android 向けパスワードマネージャー.

## 概要

アカウント情報 (サービス名や ID、パスワード等) を SQLite データベースに保存し、その DB ファイル全体を Google Drive 上のファイルとして管理する. 端末ローカルには開いている間だけ復号済みの作業コピーを持ち、アプリ終了時に暗号化して Drive へ書き戻すチェックアウト / チェックイン方式を採る.

DB ファイルは SQLCipher で全体を暗号化し、Passkey によるロック解除で利用する.

- アプリ名: passman
- パッケージ名: `com.veruxen.passman.app`

## 主な機能

- サービス一覧表示 (`service_types` によるカテゴリ分類) やサービス名検索
- サービスごとのデータ閲覧や追加、編集、削除 (EAV 形式の属性-値ペア)
- パスワード等の値のマスク表示切替やワンタップコピー
- ランダムパスワード生成
- Google Drive とのファイル同期 (オープン時ダウンロード / クローズ時アップロード)
- 複数端末間の排他制御 (ロックファイル方式)

## データストア

### 配置

- 保存先: ユーザーの Google Drive 上の可視ファイル (アプリ専用隠し領域 `appDataFolder` は使わない)
- 初回起動時に "既存ファイルを選択" または "新規作成" を選べる
- 新規作成時のファイル名やフォルダはユーザーが任意に指定 (既定名: `passman.db3` など)
- 使用スコープ: `https://www.googleapis.com/auth/drive.file`
  - アプリが作成したファイル、または Drive Picker でユーザーが選択したファイルにアクセスする

### 同期方式 (チェックアウト / チェックイン)

1. オープン時
   - Drive 上の対象ファイルを選択 (または新規作成)
   - ロックファイルを確認や取得 (後述)
   - DB ファイルをダウンロードし、Passkey 認証後に復号してローカル作業コピーを開く
2. クローズ時
   - 作業コピーを暗号化して Drive にアップロード (既存ファイルのメディア更新)
   - アップロード前にリモートの revision または更新日時を確認し、ダウンロード時から変わっていた場合は上書きせず警告や手動解決を促す
   - ロックファイルを削除

### 排他ロック

- Drive 上の DB ファイルと同じフォルダに `<ファイル名>.lock` を作成して編集中を表す
- ロックファイルの内容: 端末識別子や取得時刻 (TTL を設け、例えば 24h 以上古いものは失効扱い)
- 有効なロックが存在する場合は警告を表示し、読み取り専用で開くか中断するかを選ばせる
- 正常終了時にロックを削除. 強制終了等で残ったロックは TTL 失効またはユーザー判断で解除

## データモデル

スキーマは既存データストア `myacc.db3` を踏襲する (独自設計だが互換を保つ). 既存の `myacc.db3` は SQLCipher 化した上で Drive に移行して利用する.

| テーブル | 役割 |
|---|---|
| `service_types` | サービス分類 (`alias` 一意). 例: 金融機関やメールアカウント、クレジットカード等 |
| `services` | サービス (`name` 一意、`website` は http/https の CHECK 制約、FK → `service_types`) |
| `data_groups` | サービス内のデータグループ (1 サービスに複数アカウント等を持たせる単位) |
| `data` | EAV 形式のデータ行 `(sid, gid, attribute, value)` で一意. 例: 属性 = パスワードや ID/メール、管理番号等 |
| `data_tags` | データグループへのタグ `(gid, value)` で一意 |

外部キーは `ON DELETE CASCADE` / `ON UPDATE CASCADE` 付き.

```sql
CREATE TABLE "services" (
	"sid"				INTEGER,
	"service_type_id"	INTEGER NOT NULL,
	"name"				TEXT NOT NULL UNIQUE,
	"summary"			TEXT NOT NULL,
	"website"			TEXT NOT NULL CHECK (
		("website" LIKE 'http://%' OR "website" LIKE 'https://%')
		AND length("website") > 8
		AND "website" NOT GLOB '*[[:space:]]*'
	),
	PRIMARY KEY("sid" AUTOINCREMENT),
	FOREIGN KEY("service_type_id") REFERENCES "service_types"("service_type_id")
);

CREATE TABLE "service_types" (
	"service_type_id"	INTEGER,
	"alias"	TEXT NOT NULL UNIQUE,
	"summary"	TEXT NOT NULL,
	PRIMARY KEY("service_type_id" AUTOINCREMENT)
);

CREATE TABLE "data_groups" (
	"gid"	INTEGER,
	"summary"	TEXT NOT NULL,
	PRIMARY KEY("gid" AUTOINCREMENT)
);

CREATE TABLE "data" (
	"did"	INTEGER,
	"sid"	INTEGER NOT NULL,
	"gid"	INTEGER NOT NULL,
	"attribute"	TEXT NOT NULL,
	"value"	TEXT NOT NULL,
	"summary"	TEXT NOT NULL,
	PRIMARY KEY("did" AUTOINCREMENT),
	UNIQUE("sid","gid","attribute"),
	FOREIGN KEY("gid") REFERENCES "data_groups"("gid") ON DELETE CASCADE ON UPDATE CASCADE,
	FOREIGN KEY("sid") REFERENCES "services"("sid") ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE "data_tags" (
	"tid"	INTEGER,
	"gid"	INTEGER NOT NULL,
	"value"	TEXT NOT NULL,
	UNIQUE("gid","value"),
	PRIMARY KEY("tid" AUTOINCREMENT),
	FOREIGN KEY("gid") REFERENCES "data_groups"("gid") ON DELETE CASCADE ON UPDATE CASCADE
);
```

## セキュリティ

- DB 暗号化: SQLCipher (sqlcipher-android) により DB ファイル全体を暗号化. Drive 上やローカル保存時ともに平文にならない (平文はメモリ上の作業領域のみ)
- ロック解除: Passkey (Android Credential Manager) による認証を必須とする
  - Passkey 自体は暗号鍵を直接生成しないため、DB パスフレーズは Android Keystore 保護下に保持し、Passkey 認証成功を条件に解放する設計を基本とする
  - WebAuthn PRF 拡張による鍵導出も検討対象 (対応状況を要確認)
- マスターパスフレーズ: 平文やハードコード禁止. Keystore 経由のみで管理

## 技術スタック

- 言語: Kotlin
- UI: Jetpack Compose
- アーキテクチャ: MVVM (ViewModel + StateFlow + Repository)
- DB アクセス: Room over SQLCipher (`SupportOpenHelperFactory`)
- Drive 連携: Google Drive API v3 (REST) + Google サインイン (Credential Manager)
- Passkey: Android Credential Manager API
- minSdk: 28 目安 (Credential Manager の Passkey フローが API 28+ のため)

## 前提条件

- Google Cloud プロジェクト: 設定済み
  - Drive API 有効化や OAuth 同意画面、Android OAuth クライアント ID (SHA-1 登録) は完了している前提
  - 必要スコープ: `https://www.googleapis.com/auth/drive.file`
- Android Studio (最新安定版) / JDK 17+
- Google アカウントでのサインインが可能な実機またはエミュレータ (Passkey 利用のため Google Play services が必要)

## セットアップ

```bash
git clone <このリポジトリ>
cd passman/android_app
./gradlew assembleDebug
```

※ プロジェクト本体はこれから作成. OAuth クライアント ID 等の設定方法はコード生成後に追記する.

## ロードマップ

1. プロジェクト雛形 (Compose + Room + SQLCipher) 作成
2. Google サインイン + Drive ファイル選択または新規作成
3. 既存 `myacc.db3` の SQLCipher 移行やアップロード
4. サービス一覧や検索、詳細画面
5. 編集やパスワード生成、コピー機能
6. ロック機構や競合検知の実装
