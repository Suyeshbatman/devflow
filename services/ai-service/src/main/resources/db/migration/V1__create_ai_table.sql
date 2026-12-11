-- V1: AI background jobs + the transactional outbox.

CREATE TABLE ai_jobs (
                         id           UUID          NOT NULL,
                         owner_id     UUID          NOT NULL,           -- the JWT "sub" (no FK: users live in another service)
                         type         VARCHAR(30)   NOT NULL,
                         status       VARCHAR(20)   NOT NULL,
                         request_json TEXT          NOT NULL,           -- the original request, re-read by the worker
                         result_json  TEXT,                             -- filled when SUCCEEDED
                         error        VARCHAR(1000),                    -- filled when FAILED
                         created_at   TIMESTAMPTZ   NOT NULL,
                         started_at   TIMESTAMPTZ,
                         finished_at  TIMESTAMPTZ,
                         CONSTRAINT pk_ai_jobs PRIMARY KEY (id),
                         CONSTRAINT ck_ai_jobs_type   CHECK (type   IN ('PR_SUMMARY', 'CODE_REVIEW')),
                         CONSTRAINT ck_ai_jobs_status CHECK (status IN ('QUEUED', 'RUNNING', 'SUCCEEDED', 'FAILED'))
);

-- For "my latest jobs".
CREATE INDEX idx_ai_jobs_owner_created ON ai_jobs (owner_id, created_at DESC);

CREATE TABLE outbox_events (
                               id           UUID          NOT NULL,
                               topic        VARCHAR(200)  NOT NULL,           -- which Kafka topic to publish to
                               message_key  VARCHAR(200)  NOT NULL,           -- the Kafka key (decides the partition)
                               payload      TEXT          NOT NULL,           -- the message body, already JSON
                               created_at   TIMESTAMPTZ   NOT NULL,
                               published_at TIMESTAMPTZ,                      -- NULL = not sent yet
                               CONSTRAINT pk_outbox_events PRIMARY KEY (id)
);

-- A PARTIAL INDEX: it only contains rows matching the WHERE clause, so it stays small
-- even after millions of events have been published.
CREATE INDEX idx_outbox_unpublished ON outbox_events (created_at) WHERE published_at IS NULL;