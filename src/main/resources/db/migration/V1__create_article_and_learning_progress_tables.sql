CREATE TABLE articles (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    series_id TEXT NOT NULL,
    url TEXT,
    sort_order INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE learning_progress (
    article_id TEXT PRIMARY KEY REFERENCES articles (id),
    status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    notes TEXT,
    questions TEXT,
    exercise_status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (exercise_status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    last_studied_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
