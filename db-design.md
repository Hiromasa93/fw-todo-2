# DB設計書

## 1. 文書の目的

この文書では、やることアプリがデータを保存する方法を定めます。対象は MySQL の `todos` テーブル1つです。画面の配置や見た目は、別途作成する画面設計書で定めます。

## 2. テーブル一覧

| テーブル名 | 保存する内容 | 1行が表すもの |
|---|---|---|
| `todos` | やることと、その状態・日付 | 1件のやること |

## 3. `todos` テーブル

### 3.1 カラム定義

| カラム名 | 型 | 必須 | 初期値・自動設定 | 説明 |
|---|---|---|---|---|
| `id` | `BIGINT` | はい | 自動で1ずつ増加 | 行を見分ける番号。主キー（各行に重複しない識別番号） |
| `title` | `VARCHAR(255)` | はい | なし | やること |
| `detail` | `VARCHAR(255)` | いいえ | なし | メモ |
| `category` | `VARCHAR(255)` | はい | なし | ジャンル |
| `priority` | `INT` | はい | `2` | 優先度。`1`＝高、`2`＝中、`3`＝低 |
| `due_date` | `DATE` | いいえ | なし | 期限。日付のみを保存 |
| `completed` | `BOOLEAN` | はい | `FALSE`（未完了） | 完了状態。`TRUE`＝完了、`FALSE`＝未完了 |
| `pinned` | `BOOLEAN` | はい | `FALSE`（印なし） | 印の状態。`TRUE`＝印あり、`FALSE`＝印なし |
| `created_at` | `DATETIME` | はい | MySQLが登録時に設定 | 登録した日時。入力画面からは入力しない |
| `updated_at` | `DATETIME` | はい | MySQLが登録時と更新時に設定 | 最後に直した日時。入力画面からは入力しない |
| `deleted_at` | `DATETIME` | いいえ | なし | 削除扱いにした日時。`NULL`（空）の行は通常の項目 |

### 3.2 キーと制約

- `id` は主キー（行を一意に識別する値）です。
- `id` は自動採番（新しい行ごとに番号を自動で増やす仕組み）です。
- `title`、`category`、`priority`、`completed`、`pinned`、`created_at`、`updated_at` は `NOT NULL`（空の値を許さない設定）です。
- `detail` と `due_date` は `NULL`（値なし）を許可します。
- `priority` の初期値は `2`（中）、`completed` の初期値は `FALSE`（未完了）、`pinned` の初期値は `FALSE`（印なし）です。
- ジャンルとして保存する値は「デザイン」「マーケティング」「プログラミング」「資格」「就職活動」のいずれかです。選択肢の確認はアプリ側で行います。

### 3.3 CREATE TABLE 文（DDL）

DDL（テーブルを作成するためのSQL文）は次のとおりです。

```sql
CREATE TABLE todos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    detail VARCHAR(255) NULL,
    category VARCHAR(255) NOT NULL,
    priority INT NOT NULL DEFAULT 2,
    due_date DATE NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at DATETIME NULL,
    PRIMARY KEY (id)
);
```

### 初期管理者の設定

新規登録ユーザーは安全のため `USER` ロールになります。管理画面を使う最初の管理者は、登録後に管理者権限をDBで一度だけ付与してください。

```sql
UPDATE users SET role = 'ADMIN' WHERE username = '登録したユーザー名';
```

以後は管理画面（`/admin/users`）からロールを管理できます。既存のToDoは所有者カラム追加時に、最初に登録されたユーザーへ割り当てられます。

### 3.4 値の扱い

| 保存する項目 | 保存値 | アプリでの扱い |
|---|---|---|
| 優先度 | `1` / `2` / `3` | 画面ではそれぞれ「高」/「中」/「低」と表示 |
| 完了状態 | `TRUE` / `FALSE` | 画面ではそれぞれ「完了」/「未完了」と表示 |
| ジャンル | 5種類の固定文字列 | 選択肢から選び、自由入力はさせない |
| 期限 | 日付または値なし | 近い順・遠い順の並び替えに利用 |

## 4. 要件とカラムの対応

| 要件 | 対応するカラム | 対応内容 |
|---|---|---|
| 各項目を番号で識別し、`/todos/{id}/edit`・`/todos/{id}/delete` で対象を指定する（要件定義書 4.3、4.4、6.3） | `id` | 主キーをURLの `{id}` に対応させます。存在しない番号の判定にも使います。 |
| やることを登録し、一覧に表示する（4.1、4.2） | `title` | やることの名前を保存します。必須、255文字以内です。 |
| メモを登録・編集する（4.2、4.3） | `detail` | 任意のメモを保存します。最大255文字です。 |
| ジャンルを選んで登録し、ジャンルで絞り込む（4.2、4.5、5.2） | `category` | 固定5種類のジャンルを保存します。一致するジャンルの絞り込みに使います。 |
| 優先度を登録し、一覧に表示する（4.1、4.2、5.2） | `priority` | `1`、`2`、`3` で高・中・低を保存します。未指定時の初期値は中です。 |
| 期限を登録し、期限順に並び替える（4.2、4.6） | `due_date` | 任意の期限を保存し、近い順または遠い順に並べるときに使います。 |
| 完了状態を編集し、一覧に表示する（4.1、4.3、5.2） | `completed` | 未完了・完了を真偽値で保存します。初期状態は未完了です。 |
| 登録日時を自動で記録し、入力画面では入力させない（5.1） | `created_at` | 行の登録時にMySQLが日時を設定します。 |
| 最後に直した日時を自動で記録し、入力画面では入力させない（5.1） | `updated_at` | 登録時と更新時にMySQLが日時を設定します。 |
| 名前の一部一致で絞り込む（4.5） | `title` | 入力語を含む名前を検索します。 |
| 登録・編集・削除の対象IDを操作記録に残す（8） | `id` | 対象を特定するIDです。操作の種類と合わせた記録の保存先は、この要件では指定されていません。 |

## 5. 保存・検索の補足

- 削除は `deleted_at` に日時を入れて表し、復元は `NULL`（空）に戻します。通常の一覧・API・MCP道具では `deleted_at IS NULL` の行だけを扱います。
- 既存のデータベースには次のSQLを一度実行して列を追加します。

```sql
ALTER TABLE todos ADD COLUMN deleted_at DATETIME NULL;
```
- 名前検索は `title` の一部一致、ジャンル検索は `category` の完全一致で行います。両条件がある場合は両方に合う行に絞ります。
- 期限順の並び替えは `due_date` を使います。初回表示は期限が近い順です。
- 操作記録（登録／編集／削除と対象IDを残す記録）の詳細な保存方法は、要件で `todos` 以外の保存先が定められていないため、このテーブル設計には含めません。操作記録にタイトルやメモは含めません。
- ログイン、複数利用者の識別、添付ファイル、完了日時は対象外です。
