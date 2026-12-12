-- Billing-owned, platform-level tables (not tenant data); tenant tables live in db/tenant-schema.sql.

CREATE TABLE IF NOT EXISTS public.tenant_api_usage (
    tenant_id     UUID                     NOT NULL,
    usage_date    DATE                     NOT NULL,
    service       VARCHAR(64)              NOT NULL,
    call_count    BIGINT                   NOT NULL DEFAULT 0,
    error_count   BIGINT                   NOT NULL DEFAULT 0,
    last_event_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (tenant_id, usage_date, service)
);

-- Kafka delivers at-least-once; an event id is counted only if it can be inserted here.
CREATE TABLE IF NOT EXISTS public.processed_events (
    event_id     UUID PRIMARY KEY,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Tenants without a row are on the FREE plan.
CREATE TABLE IF NOT EXISTS public.tenant_plans (
    tenant_id  UUID PRIMARY KEY,
    plan       VARCHAR(20)              NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
