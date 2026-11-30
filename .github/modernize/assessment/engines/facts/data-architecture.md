# Data Architecture & Persistence Layer

The application now connects to a local PostgreSQL database and applies an initial Flyway migration for the `articles` and `learning_progress` tables. Java entity mappings and repositories remain planned for later phases.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| java-learning-tracker | PostgreSQL | local development | PostgreSQL JDBC driver | `jdbc:postgresql://127.0.0.1:5433/java_learning_tracker`; credentials are externalized; Spring Boot uses its default HikariCP pool | Flyway `V1__create_article_and_learning_progress_tables.sql` |

The database is provided by Docker Compose and bound to the host loopback interface. Schema changes use versioned Flyway migrations rather than ORM-generated schema updates. Credentials are loaded from the ignored local `.env` file or environment variables.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| java-learning-tracker | `articles`, `learning_progress` | None; Spring JDBC and Flyway are used for database access and migrations | None | One local PostgreSQL database; the initial schema exists, but Java entities and repositories do not |

## Entity Model

The database schema separates article catalog data from per-article learning state. Article and LearningProgress have a one-to-one relationship; Java entity mappings and article registration behavior will be added in later phases.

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

The design source is [data-model.md](../../../../../docs/data-model.md). The migration creates the tables and constraints, but entity classes, ORM mappings, transaction annotations, and repositories do not exist yet.

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| java-learning-tracker | ArticleRepository, planned | `findById`, paged search by optional series, status, and text | Load an article or return a filtered and paged catalog |
| java-learning-tracker | LearningProgressRepository, planned | `findByArticleId`, `save` | Load and persist the progress associated with one article |

The method names are conceptual and will be aligned with the selected Spring Data JPA approach during implementation. No repository interface exists yet.

## Caching Strategy

No application cache is planned for the initial version. The local article catalog and learning records will be read from PostgreSQL. There is no cache provider, TTL, eviction policy, or second-level ORM cache configured.

## Data Ownership Boundaries

The application owns its Article and LearningProgress tables in a database dedicated to this application. Application services and repositories will be added in later phases; there are no other services, shared database consumers, or cross-service data access paths.

The application will not read, edit, or synchronize the source blog's Markdown files. Article identifiers and metadata will be entered through the API in the initial version.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification (PII/PHI/PCI/None) | Controls in Place |
|---|---|---|---|
| Article | None intended | None | Not implemented yet |
| LearningProgress | `notes` and `questions` are user-entered text and may contain personal details if the user chooses to record them | No PII, PHI, or PCI is required by the data model | The application will be local-only and will not intentionally collect sensitive data. Field-level encryption and masking are not planned; protection of the local disk depends on host operating-system controls. |
