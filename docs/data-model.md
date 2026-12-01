# データモデル

## 1. 概要

記事の基本情報と、利用者の学習状況を別のエンティティとして管理する。初期版は単一ユーザーを前提とするため、ユーザーIDは保持しない。

```text
Article 1 ─── 0..1 LearningProgress
```

記事登録時に未着手の`LearningProgress`を作成する。記事一覧はArticleとLearningProgressをまとめて返す。

## 2. Article

記事カタログの一件を表す。初期版ではAPIから手動で登録する。

| 属性 | 型の案 | 制約・用途 |
| --- | --- | --- |
| id | String | 主キー。`java-basics-01`のような記事ID |
| title | String | 一覧と検索に表示する記事タイトル |
| seriesId | String | シリーズID。カテゴリ記事では分類IDとして扱う |
| url | String | 記事を開くためのURL。初期値は任意 |
| sortOrder | Integer | シリーズ内の表示順 |
| createdAt | Instant | 登録日時 |
| updatedAt | Instant | 最終更新日時 |

## 3. LearningProgress

記事ごとの学習状況を表す。`articleId`を主キー兼Articleへの外部キーとし、記事と一対一で関連づける。

| 属性 | 型の案 | 制約・用途 |
| --- | --- | --- |
| articleId | String | Articleへの外部キー |
| status | Enum | `NOT_STARTED`、`IN_PROGRESS`、`COMPLETED` |
| notes | Text | 学んだ内容や気づき |
| questions | Text | あとで調べたい疑問 |
| exerciseStatus | Enum | `NOT_STARTED`、`IN_PROGRESS`、`COMPLETED` |
| lastStudiedAt | Instant | 学習状況またはメモを最後に更新した日時 |
| updatedAt | Instant | レコード更新日時 |

## 4. 制約と振る舞い

- Articleの`id`は一意とし、重複登録を拒否する
- 記事IDとシリーズIDは小文字英数字をハイフンで区切った形式とし、タイトルは空にできない
- `sortOrder`は0以上とし、記事URLは省略できる
- Articleを登録すると、対応するLearningProgressを未着手状態で作成する
- LearningProgressはArticleなしでは作成できない
- 初期版では記事削除APIを提供しない。誤操作による学習メモの消失を避ける
- 学習状態や演習状態は定義済みの値だけを受け付ける
- PUTによる更新では状態とメモを含む学習状況全体を置き換え、`notes`と`questions`の`null`は値の消去として扱う
- 学習記録の`lastStudiedAt`と`updatedAt`はサーバー側で設定し、クライアントから任意の時刻を指定できない

## 5. 検索と並び順

記事一覧はArticleとLearningProgressをまとめて返す。ページ番号は0始まりで、初期表示は20件、1ページの上限は100件とする。並び順はシリーズID、sortOrder、記事IDの順とし、検索条件は後続フェーズで追加する。

## 6. マイグレーション

初期スキーマはFlywayのバージョン管理されたマイグレーションで作成する。既存マイグレーションを書き換えず、新しい変更は追加マイグレーションとして適用する。
