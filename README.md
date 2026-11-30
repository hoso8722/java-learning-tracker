# Java Learning Tracker

Javaの記事を読みながら、学習状況、メモ、疑問点、演習の進捗を記録するためのアプリです。

設計・仕様から段階的に実装し、学習単位ごとにアプリをコミットします。各コミットの内容は、ブログ側の対応する未公開記事で記録します。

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
