-- Idempotency log: one row per event already applied. The PRIMARY KEY makes a duplicate
-- insert impossible, which is how we detect redelivered events.
CREATE TABLE processed_events(
    event_id UUID NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_processed_events PRIMARY KEY (event_id)
);

-- Running totals per product. product_id is copied from the event: there's no foreign key,
-- because products live in ANOTHER service's database.
CREATE TABLE product_sales(
    product_id UUID NOT NULL,
    product_name VARCHAR(120) NOT NULL,
    seller_id UUID NOT NULL,
    units_sold BIGINT NOT NULL,
    revenue NUMERIC(14, 2) NOT NULL,
    order_count BIGINT NOT NULL,
    last_sold_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_product_sales PRIMARY KEY (product_id)
);

-- For "top products by revenue".
CREATE INDEX idx_product_sales_revenue ON product_sales(revenue DESC);

-- Running totals per seller.
CREATE TABLE seller_sales(
    seller_id UUID NOT NULL,
    units_sold BIGINT NOT NULL,
    revenue NUMERIC(14, 2) NOT NULL,
    last_sold_at TIMESTAMPTZ NOT NULL,
    order_count BIGINT NOT NULL,
    CONSTRAINT pk_seller_sales PRIMARY KEY (seller_id)
);