# API & Service Communication Contracts

この文書は、Java Learning TrackerのAPI契約です。アプリの起動基盤、health endpoint、記事登録・取得API、学習状況の取得・更新APIを実装済みです。検索条件は後続フェーズで実装します。

## Service Catalog

| Service | Port | Category | Purpose |
| --- | ---: | --- | --- |
| java-learning-tracker | 8080 | API Layer | ループバックで待ち受けるSpring Boot REST API。記事カタログと学習状況の機能を段階的に追加する |
| PostgreSQL | 5433 | Infrastructure | 記事情報と学習記録を永続化するローカルデータベース |

## API Endpoints Inventory

| Service | Method | Path | Request Type | Response Type | Status |
| --- | --- | --- | --- | --- | --- |
| java-learning-tracker | POST | /api/v1/articles | ArticleCreateRequest | ArticleResponse | 実装済み: 201、400、409 |
| java-learning-tracker | GET | /api/v1/articles | query: page, size | ArticlePageResponse | 実装済み: 200、400 |
| java-learning-tracker | GET | /api/v1/articles/{articleId} | path: articleId | ArticleDetailResponse | 実装済み: 200、404 |
| java-learning-tracker | GET | /api/v1/articles | query: q, seriesId, status | ArticlePageResponse | 後続フェーズ |
| java-learning-tracker | PUT | /api/v1/articles/{articleId}/progress | LearningProgressUpdateRequest | LearningProgressResponse | 実装済み: 200、400、404 |
| java-learning-tracker | GET | /api/v1/articles/{articleId}/progress | path: articleId | LearningProgressResponse | 実装済み: 200、404 |

記事登録では、記事IDとシリーズIDを小文字英数字とハイフンの形式に限定し、タイトルを必須とします。`sortOrder`には0以上の整数を指定し、URLは省略できます。重複した記事IDには409、入力不備には400をProblem Details形式で返します。

記事一覧の`page`は0始まりで、初期値は0です。`size`の初期値は20で、1から100までを受け付けます。ページ応答の`items`には記事情報と学習状況を含め、順序はシリーズID、sortOrder、記事IDで固定します。検索条件は後続フェーズで追加します。

学習状況のPUTは全項目を置き換えます。`status`と`exerciseStatus`は`NOT_STARTED`、`IN_PROGRESS`、`COMPLETED`のいずれかを必須とし、`notes`と`questions`はnullを指定して消去できます。`lastStudiedAt`と`updatedAt`は更新時にサーバー側で設定します。記事が存在しない場合は404、要求値が不正な場合は400をProblem Details形式で返します。

## Management & Observability Endpoints

| Service | Endpoint | Custom Metrics |
| --- | --- | --- |
| java-learning-tracker | /actuator/health | 実装済み。PostgreSQLの接続状態を含み、独自メトリクスは設けない |

## DTOs & Contracts

| DTO | Role |
| --- | --- |
| ArticleCreateRequest | 記事カタログ作成の要求本文。`id`, `title`, `seriesId`, `url`, `sortOrder`を受け取る |
| ArticleResponse | 登録された記事情報と`createdAt`、`updatedAt`を返す |
| ArticleDetailResponse | `article`と`progress`を持つ記事詳細応答 |
| ArticlePageResponse | ArticleDetailResponseの`items`と`page`、`size`、`totalElements`、`totalPages`を持つ一覧応答 |
| LearningProgressUpdateRequest | `status`、`notes`、`questions`、`exerciseStatus`を受け取る全置換の要求本文 |
| LearningProgressResponse | 状態、メモ、疑問点、演習状況、サーバーが設定する日時を返す |
| ProblemDetail | SpringのProblem Details応答。入力不備はフィールド名を含む |

記事登録のDTOはJava recordで定義し、シリアライズ形式はJSONです。その他のDTOは後続機能の実装時に確定します。

## Communication Patterns

- クライアントからAPIへの通信は同期HTTP/JSONとする
- Controller、Application Service、Repository間は同一プロセス内の同期呼び出しとする
- RepositoryからPostgreSQLへの通信は同期的なDBアクセスとする
- 初期版ではメッセージブローカー、サービスディスカバリー、API Gateway、再試行、サーキットブレーカーを導入しない
- 初期版では認証・認可を設けない。アプリをループバックアドレスに限定し、外部ネットワークへ公開しない
- 記事本文やブログリポジトリとの同期は行わない

## Service Technology Matrix

| Service | Web | Data Access | Discovery | Gateway | Actuator | Cache | Metrics |
| --- | --- | --- | --- | --- | --- | --- | --- |
| java-learning-tracker | Spring MVC | Spring JDBC repositories and Flyway | None | None | Health endpoint and database health check implemented | None | None |
| PostgreSQL | N/A | Relational database | None | None | Database health checked by application | None | None |

## Service Communication Sequence

<!-- mermaid-checked: every participant uses `participant Id as "Label"`, no \n in aliases/messages/notes, every alt/opt/loop closed by end, no `:` inside any alias -->
~~~mermaid
sequenceDiagram
    participant Client as "HTTP Client"
    participant Api as "Spring Boot API"
    participant Service as "Learning Progress Service"
    participant Repository as "Learning Progress Repository"
    participant DB as "PostgreSQL"

    Client->>Api: PUT /api/v1/articles/{articleId}/progress
    Api->>Service: update(articleId, request)
    Service->>Repository: update(articleId, fields)
    Repository->>DB: UPDATE progress RETURNING row
    DB-->>Repository: Updated progress or no row
    alt Article progress does not exist
        Service-->>Api: Not found
        Api-->>Client: 404 Problem Details
    else Article progress exists
        Service-->>Api: LearningProgressResponse
        Api-->>Client: 200 LearningProgressResponse
    end
~~~
