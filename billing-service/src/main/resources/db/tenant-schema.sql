CREATE TABLE IF NOT EXISTS notes (
    id         UUID PRIMARY KEY,
    text       VARCHAR(255)             NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
