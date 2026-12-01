# Data Architecture & Persistence Layer

The application stores article catalog data and learning progress in PostgreSQL, with Flyway managing the schema and Spring JDBC repositories handling persistence. Article registration creates the article and its initial progress row; the API reads and updates each article's progress.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| java-learning-tracker | PostgreSQL | local development | PostgreSQL JDBC driver | `jdbc:postgresql://127.0.0.1:5433/java_learning_tracker`; credentials are externalized; Spring Boot uses its default HikariCP pool | Flyway `V1__create_article_and_learning_progress_tables.sql` |

The database is provided by Docker Compose and bound to the host loopback interface. Schema changes use versioned Flyway migrations rather than ORM-generated schema updates. Credentials are loaded from the ignored local `.env` file or environment variables.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| java-learning-tracker | `articles`, `learning_progress` | None; Spring JDBC repositories and Flyway | None | Registration writes both tables transactionally; progress updates write server-side timestamps |

## Entity Model

The database schema separates article catalog data from per-article learning state. Article and LearningProgress have a one-to-one relationship. The application uses Java records as JDBC-mapped values and does not use ORM entity mappings.

<!-- mermaid-checked: every attribute is `<type> <name> [<key>] ["<description>"]` with at most one of PK/FK/UK, no \n in descriptions, no {} in descriptions, every relationship label is double-quoted -->
~~~mermaid
erDiagram
    Article ||--|| LearningProgress : "tracks learning"
    Article {
        string id PK
        string title
        string seriesId
        string url
        int sortOrder
        datetime createdAt
        datetime updatedAt
    }
    LearningProgress {
        string articleId PK "also FK to Article"
        string status
        string notes
        string questions
        string exerciseStatus
        datetime lastStudiedAt
        datetime updatedAt
    }
~~~

The design source is [data-model.md](../../../../../docs/data-model.md). The V1 migration creates the tables and constraints. Article registration uses a transaction across the article and initial progress inserts.

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| java-learning-tracker | `ArticleRepository` (`src/main/java/dev/learningtracker/article/ArticleRepository.java`) | `insert(NewArticle): Article`, `findCatalogEntryById(String): Optional<ArticleCatalogEntry>`, `findCatalogPage(int, long): List<ArticleCatalogEntry>`, `count(): long` | Register, retrieve, and page through articles with their progress |
| java-learning-tracker | `LearningProgressRepository` (`src/main/java/dev/learningtracker/progress/LearningProgressRepository.java`) | `createInitialProgress(String): void`, `findByArticleId(String): Optional<LearningProgress>`, `update(String, LearningStatus, String, String, ExerciseStatus): Optional<LearningProgress>` | Create, retrieve, and update article learning progress; successful updates set timestamps in PostgreSQL |

Both repositories use Spring JDBC. Article uniqueness is enforced by the database primary key, and the application translates duplicate-key errors into HTTP 409.

## Caching Strategy

No application cache is planned for the initial version. The local article catalog and learning records will be read from PostgreSQL. There is no cache provider, TTL, eviction policy, or second-level ORM cache configured.

## Data Ownership Boundaries

The application owns its Article and LearningProgress tables in a database dedicated to this application. Article registration coordinates both repository writes in one transaction, and the learning-progress service updates one progress row through its repository. There are no other services, shared database consumers, or cross-service data access paths.

The application will not read, edit, or synchronize the source blog's Markdown files. Article identifiers and metadata will be entered through the API in the initial version.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification (PII/PHI/PCI/None) | Controls in Place |
|---|---|---|---|
| Article | None intended | None | Not implemented yet |
| LearningProgress | `notes` and `questions` are user-entered text and may contain personal details if the user chooses to record them | No PII, PHI, or PCI is required by the data model | The application will be local-only and will not intentionally collect sensitive data. Field-level encryption and masking are not planned; protection of the local disk depends on host operating-system controls. |
