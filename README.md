# Java Learning Tracker

Javaの記事を読みながら、学習状況、メモ、疑問点、演習の進捗を記録するためのアプリです。

設計・仕様から段階的に実装し、学習単位ごとにアプリをコミットします。各コミットの内容は、ブログ側の対応する未公開記事で記録します。第1段階の設計資料はコミット済みです。

## 設計資料

- [要件定義](docs/requirements.md)
- [アーキテクチャ設計](docs/architecture.md)
- [データモデル](docs/data-model.md)
- [データアーキテクチャ案](.github/modernize/assessment/engines/facts/data-architecture.md)
- [実装計画](docs/implementation-plan.md)
- [コミットと記事シリーズの運用](docs/article-series.md)
- [API契約案](.github/modernize/assessment/engines/facts/api-service-contracts.md)

## 初期版の方針

- Java 21を使い、Spring BootのREST APIとして作る
- 利用者は本人のみとし、初期版では認証を設けない
- PostgreSQLに学習記録を保存する
- 記事本文やブログの`drafts/`は編集せず、記事IDなどの情報と学習記録だけを扱う
- ローカルPCでの利用を前提とし、外部公開しない

## 学習用の実験コード

`learning-labs/`には、アプリの機能を実装する前に試した、機能固有の小さなJava実験を置きます。ここにあるコードは学習用で、アプリの起動や実行には使いません。記事シリーズ全般の練習コードとは分け、一時的な試行コードはコミットしません。詳しくは[learning-labs/README.md](learning-labs/README.md)を参照してください。

## PostgreSQLとアプリの起動

JDK 21とDocker Composeを用意します。`.env.example`を`.env`へコピーし、ローカル利用専用の`DB_USER`と`DB_PASSWORD`を設定してください。`.env`はGit管理対象外です。

### WSL2でDocker Desktopを使う場合

Docker Desktopの設定でWSL2ディストリビューションとの連携を有効にします。

1. Docker Desktopを起動し、**Settings > General**で**Use the WSL 2 based engine**を有効にします。
2. **Settings > Resources > WSL Integration**で、使用するディストリビューション（例: Ubuntu）の連携を有効にし、**Apply & restart**を選びます。
3. WSL2のターミナルを開き、プロジェクトのディレクトリでDocker CLIとComposeが使えることを確認します。

```bash
docker --version
docker compose version
```

Docker DesktopのWSL連携を使う場合、WSLディストリビューション内にDocker Engineを別途インストールする必要はありません。プロジェクトはWindows側の`/mnt/c`配下ではなく、WSLのホームディレクトリ配下（例: `~/java-learning-tracker`）に置くと、ファイルアクセスやビルドが快適です。

```bash
cp .env.example .env
docker compose up -d --wait
./mvnw test
./mvnw spring-boot:run
```

PostgreSQLはホストの`127.0.0.1:5433`だけで待ち受けます。このプロジェクトでは、標準の5432番ポートと区別するため、ホスト側に5433番を割り当てています。`.env`の接続先を変更する場合は、[compose.yaml](compose.yaml)のホスト側ポートも合わせて変更してください。

アプリの起動後、別のターミナルからhealth endpointを確認します。

```bash
curl --fail http://127.0.0.1:8080/actuator/health
```

正常時は応答に`"status":"UP"`が含まれ、DB接続もhealth checkに含まれます。アプリは`127.0.0.1`だけで待ち受けるため、別の端末から接続できません。停止するときはアプリを起動したターミナルで`Ctrl+C`を押し、DBは`docker compose down`で停止します。DBのデータは名前付きボリュームに残ります。

## 記事を登録する

アプリの起動中に`POST /api/v1/articles`へJSONを送ると、記事と未着手の学習状況を登録できます。記事IDとシリーズIDは小文字英数字をハイフンで区切り、タイトルを空にせず、`sortOrder`に0以上の数値を指定します。

```bash
curl --include --request POST http://127.0.0.1:8080/api/v1/articles \
  --header "Content-Type: application/json" \
  --data '{
    "id": "java-basics-01",
    "title": "Javaの基本",
    "seriesId": "java-basics",
    "url": null,
    "sortOrder": 1
  }'
```

登録に成功するとHTTP `201 Created`と記事情報が返ります。同じ記事IDを再度登録するとHTTP `409 Conflict`、入力に不備がある場合はHTTP `400 Bad Request`になります。

## 記事を取得する

記事IDを指定すると記事情報と学習状況を取得できます。登録されていないIDにはHTTP `404 Not Found`が返ります。

```bash
curl --fail http://127.0.0.1:8080/api/v1/articles/java-basics-01
```

記事一覧は`GET /api/v1/articles`で取得します。`page`は0始まりで、初期ページは0、初期件数は20件です。`size`には1から100までを指定できます。検索条件は後続フェーズで追加します。

```bash
curl --fail "http://127.0.0.1:8080/api/v1/articles?page=0&size=20"
```

一覧の応答には記事と学習状況をまとめた`items`、現在のページ、ページサイズ、総件数、総ページ数が含まれます。並び順はシリーズID、記事の表示順、記事IDです。

## 記事を検索する

`GET /api/v1/articles`は、query parameterで一覧を絞り込めます。指定した条件をすべて満たす記事だけが返ります。

| query parameter | 内容 |
| --- | --- |
| `q` | 記事IDまたはタイトルの部分一致。大文字小文字は区別しません。`%`と`_`は文字として扱います |
| `seriesId` | シリーズIDが一致する記事 |
| `status` | 学習状態が一致する記事。`NOT_STARTED`、`IN_PROGRESS`、`COMPLETED`のいずれか |
| `page`、`size` | 検索結果のページ指定。初期値は`0`と`20` |

```bash
curl --fail "http://127.0.0.1:8080/api/v1/articles?q=java&seriesId=java-basics&status=IN_PROGRESS"
```

空文字や空白だけの`q`と`seriesId`は、指定しなかった場合と同じです。`status`に定義にない値を指定するとHTTP `400 Bad Request`になります。該当する記事がない場合は、HTTP `200 OK`で`items`が空、`totalElements`と`totalPages`が`0`の応答を返します。

## 学習状況を更新する

`GET /api/v1/articles/{articleId}/progress`で学習状況を取得し、`PUT`で状態やメモを置き換えます。`status`と`exerciseStatus`には`NOT_STARTED`、`IN_PROGRESS`、`COMPLETED`のいずれかを指定してください。`notes`と`questions`は省略可能なテキストで、`null`を指定すると値を消去します。

```bash
curl --include http://127.0.0.1:8080/api/v1/articles/java-basics-01/progress
curl --include --request PUT http://127.0.0.1:8080/api/v1/articles/java-basics-01/progress \
  --header "Content-Type: application/json" \
  --data '{
    "status": "IN_PROGRESS",
    "notes": "コレクションの記事を読んだ",
    "questions": "ListとSetの使い分けを復習する",
    "exerciseStatus": "IN_PROGRESS"
  }'
```

更新に成功するとHTTP `200 OK`と更新後の学習状況が返ります。`lastStudiedAt`と`updatedAt`はサーバーが設定します。必須の状態値がない場合や状態値が不正な場合はHTTP `400 Bad Request`、登録されていない記事IDにはHTTP `404 Not Found`が返ります。
