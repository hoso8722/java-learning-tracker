# API & Service Communication Contracts

この文書は、Java Learning TrackerのAPI契約です。アプリの起動基盤とhealth endpointは実装済みです。記事カタログと学習記録のエンドポイントは、後続フェーズの提案です。

## Service Catalog

| Service | Port | Category | Purpose |
| --- | ---: | --- | --- |
| java-learning-tracker | 8080 | API Layer | ループバックで待ち受けるSpring Boot REST API。記事カタログと学習状況の機能を段階的に追加する |
| PostgreSQL | 5433 | Infrastructure | 記事情報と学習記録を永続化するローカルデータベース |

## API Endpoints Inventory

| Service | Method | Path | Request Type | Response Type |
| --- | --- | --- | --- | --- |
| java-learning-tracker | POST | /api/v1/articles | ArticleCreateRequest | ArticleResponse、201 |
| java-learning-tracker | GET | /api/v1/articles | query: q, seriesId, status, page, size | ArticlePageResponse、200 |
| java-learning-tracker | GET | /api/v1/articles/{articleId} | path: articleId | ArticleDetailResponse、200または404 |
| java-learning-tracker | PUT | /api/v1/articles/{articleId}/progress | LearningProgressUpdateRequest | LearningProgressResponse、200または400・404 |
| java-learning-tracker | GET | /api/v1/articles/{articleId}/progress | path: articleId | LearningProgressResponse、200または404 |

重複した記事IDの登録には409を返します。入力不備には400を返します。APIのパスは初期案であり、実装前レビューで確定します。

## Management & Observability Endpoints

| Service | Endpoint | Custom Metrics |
| --- | --- | --- |
| java-learning-tracker | /actuator/health | 実装済み。PostgreSQLの接続状態を含み、独自メトリクスは設けない |

## DTOs & Contracts

| DTO | Role |
| --- | --- |
| ArticleCreateRequest | 記事カタログ作成の要求本文 |
| ArticleResponse | 記事カタログの応答 |
| ArticleDetailResponse | 記事情報と学習状況をまとめる応答 |
| ArticlePageResponse | ページ情報を含む記事一覧の応答 |
| LearningProgressUpdateRequest | 学習状況更新の要求本文 |
| LearningProgressResponse | 学習状況の応答 |
| ApiErrorResponse | HTTPエラーのProblem Details応答 |

DTOの入出力フィールドは[データモデル](../../../../../docs/data-model.md)と要件定義に基づいて実装時に確定します。Java recordなどの不変DTOを優先します。シリアライズ形式はJSONです。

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
| java-learning-tracker | Spring MVC | Spring JDBC and Flyway; Spring Data JPA planned | None | None | Health endpoint and database health check implemented | None | None |
| PostgreSQL | N/A | Relational database | None | None | Database health checked by application | None | None |

## Service Communication Sequence

<!-- mermaid-checked: every participant uses `participant Id as "Label"`, no \n in aliases/messages/notes, every alt/opt/loop closed by end, no `:` inside any alias -->
~~~mermaid
sequenceDiagram
    participant Client as "HTTP Client"
    participant Api as "Spring Boot API"
    participant Service as "Learning Service"
    participant Repository as "Article Repository"
    participant DB as "PostgreSQL"

    Client->>Api: PUT /api/v1/articles/{articleId}/progress
    Api->>Service: updateProgress(articleId, request)
    Service->>Repository: findByArticleId(articleId)
    Repository->>DB: SELECT article and progress
    DB-->>Repository: Article and progress row
    Repository-->>Service: Existing progress
    alt Article does not exist
        Service-->>Api: Not found
        Api-->>Client: 404 Problem Details
    else Article exists
        Service->>Repository: save(updatedProgress)
        Repository->>DB: UPDATE learning progress
        DB-->>Repository: Updated row
        Repository-->>Service: Saved progress
        Service-->>Api: LearningProgressResponse
        Api-->>Client: 200 LearningProgressResponse
    end
~~~
