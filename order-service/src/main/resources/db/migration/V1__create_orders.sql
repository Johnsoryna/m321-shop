CREATE TABLE orders (
    id          UUID PRIMARY KEY,
    customer_id UUID           NOT NULL,
    status      VARCHAR(20)    NOT NULL,
    total       NUMERIC(12, 2) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE order_item (
    order_id   UUID           NOT NULL REFERENCES orders (id),
    product_id VARCHAR(100)   NOT NULL,
    name       VARCHAR(255)   NOT NULL,
    unit_price NUMERIC(10, 2) NOT NULL,
    quantity   INTEGER        NOT NULL
);

CREATE INDEX idx_orders_customer ON orders (customer_id);
CREATE INDEX idx_order_item_order ON order_item (order_id);
