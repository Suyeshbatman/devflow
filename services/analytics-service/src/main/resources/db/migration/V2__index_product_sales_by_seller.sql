-- V2: speeds up "one seller's products, highest revenue first"
-- (findTop50BySellerIdOrderByRevenueDesc). seller_id first = jump to that seller's rows;
-- revenue DESC second = they're already in the order the query wants.
CREATE INDEX idx_product_sales_seller_revenue ON product_sales (seller_id, revenue DESC);