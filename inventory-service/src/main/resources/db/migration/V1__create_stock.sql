CREATE TABLE stock (
    product_id VARCHAR(100) PRIMARY KEY,
    quantity   INTEGER NOT NULL CHECK (quantity >= 0)
);
