# Data Architecture & Persistence Layer

The proposed initial data layer has two related entities stored in one local PostgreSQL database. The application has not been implemented yet, so database settings, repositories, and mappings below are design proposals rather than discovered runtime configuration.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| java-learning-tracker | PostgreSQL, proposed | local development | PostgreSQL JDBC driver, planned | Local database; exact URL and pool settings to be selected during implementation | Flyway, proposed |

No database profile, driver dependency, connection pool, or migration has been configured yet. Schema changes are planned to use versioned Flyway migrations rather than ORM-generated schema updates. Credentials must be provided outside source control.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| java-learning-tracker | Article, LearningProgress, planned | Spring Data JPA, proposed | None planned | Single application and database; schema is not implemented |

## Entity Model

The planned model separates article catalog data from per-article learning state. Article and LearningProgress will have a one-to-one relationship; the service will create the initial progress record when an article is registered.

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

The design source is [data-model.md](../../../../../docs/data-model.md). Entity classes, ORM mappings, transaction annotations, and source file paths do not exist yet.

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| java-learning-tracker | ArticleRepository, planned | `findById`, paged search by optional series, status, and text | Load an article or return a filtered and paged catalog |
| java-learning-tracker | LearningProgressRepository, planned | `findByArticleId`, `save` | Load and persist the progress associated with one article |

The method names are conceptual and will be aligned with the selected Spring Data JPA approach during implementation. No repository interface exists yet.

## Caching Strategy

No application cache is planned for the initial version. The local article catalog and learning records will be read from PostgreSQL. There is no cache provider, TTL, eviction policy, or second-level ORM cache configured.

## Data Ownership Boundaries

The application will own its Article and LearningProgress tables in a database dedicated to this application. One application service will read and write both entities through repositories; there are no other services, shared database consumers, or cross-service data access paths.

The application will not read, edit, or synchronize the source blog's Markdown files. Article identifiers and metadata will be entered through the API in the initial version.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification (PII/PHI/PCI/None) | Controls in Place |
|---|---|---|---|
| Article | None intended | None | Not implemented yet |
| LearningProgress | `notes` and `questions` are user-entered text and may contain personal details if the user chooses to record them | No PII, PHI, or PCI is required by the data model | The application will be local-only and will not intentionally collect sensitive data. Field-level encryption and masking are not planned; protection of the local disk depends on host operating-system controls. |
