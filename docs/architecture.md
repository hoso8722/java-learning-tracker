# アーキテクチャ設計

## 1. 方針

初期版は、Java 21で動作する単一のSpring Bootアプリケーションとして実装する。HTTP REST APIを入口にし、ブラウザー画面や複数サービスへの分割は行わない。

アプリの責務をAPI、アプリケーションサービス、永続化に分ける。初期版でマイクロサービスやメッセージキューを導入せず、学習対象となる機能を動く形で一通り完成させる。

## 2. 論理構成

```text
HTTPクライアント
    │ JSON over HTTP
    ▼
REST Controller
    │ Request / Response DTO
    ▼
Application Service
    │ 業務ルールとトランザクション境界
    ▼
Repository
    │ Spring Data JPA
    ▼
PostgreSQL
```

### HTTPクライアント

初期版ではVS CodeのREST Client、curlなどを利用する。ブラウザー画面は別フェーズで検討する。

### REST Controller

HTTPパス、要求DTO、応答DTO、ステータスコードを扱う。Controllerに検索や状態遷移の業務ロジックを置かない。

### Application Service

記事登録と学習状況更新の業務ルールを実行する。データの読み書きと更新を一つの処理として扱う。

### RepositoryとPostgreSQL

Repositoryが永続化の境界となる。PostgreSQLのスキーマ変更はマイグレーションで管理し、アプリ起動時に意図しない自動DDL更新を行わない。

## 3. 技術選定案

| 領域 | 選定案 | 備考 |
| --- | --- | --- |
| 言語 | Java 21 | 学習ロードマップの基準に合わせる |
| Web | Spring Boot 4.2.0、Spring MVC | 公式要件でJava 17以上に対応することを確認し、Java 21で使用する |
| ビルド | Maven | 既存記事で学ぶMavenの内容を活用する |
| 永続化 | Spring Data JPA | Repositoryとトランザクションを学習する |
| データベース | PostgreSQL 18 | Docker Composeでローカル開発環境を用意し、ホストの5433番ポートで待ち受ける |
| スキーマ管理 | Flyway | DBスキーマの変更履歴を管理する |
| 入力検証 | Jakarta Bean Validation | DTOの入力検証に使う |
| ヘルスチェック | Spring Boot Actuator | 初期版ではhealth情報だけをローカルから確認する |
| APIテスト | JUnit、Springのテスト機能 | 単体テストとHTTP境界のテストを段階的に追加する |

Spring Bootの親POMで管理される依存バージョンを基本とし、追加するライブラリは実装時にサポート状況とJDK 21との互換性を確認して固定する。

Spring Boot 4.2.0のJava要件は[公式ドキュメント](https://docs.spring.io/spring-boot/4.2/system-requirements.html)で確認した。将来バージョンを更新する場合は、JDK 21の対応状況を改めて確認する。

## 4. 実行・ネットワーク境界

初期版は開発者本人のローカル利用に限る。HTTPサーバーはループバックアドレスにのみバインドし、外部ネットワークから接続できない構成にする。認証を実装しない代わりに、認証なしのAPIをLANやインターネットへ公開しない。

PostgreSQLのポートも、必要がなければホストのループバックに限定して公開する。DBパスワードなどの値はソースコードへ記録せず、ローカル設定から渡す。

## 5. エラー処理

- 入力形式や値が不正な場合はHTTP 400を返す
- 登録されていない記事IDを指定した場合はHTTP 404を返す
- 既に登録された記事IDを再登録した場合はHTTP 409を返す
- 応答本文はSpringのProblem Details形式を基に統一する
- DB接続などの内部エラーでは詳細情報やスタックトレースをAPI応答に含めず、サーバーログに記録する

## 6. 将来の拡張境界

REST APIと画面を分離しているため、後から画面クライアントを追加できる。複数端末で使う場合は、利用者認証、アクセス制御、TLS、バックアップ、デプロイ先を別途設計し、初期版のローカル専用構成をそのまま公開しない。
