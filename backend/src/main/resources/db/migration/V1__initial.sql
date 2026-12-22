CREATE TABLE accounts (
 id UUID PRIMARY KEY,
 email VARCHAR(254) NOT NULL UNIQUE,
 display_name VARCHAR(100) NOT NULL,
 password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN','STAFF')),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE products (
 id UUID PRIMARY KEY,
 sku VARCHAR(50) NOT NULL UNIQUE,
 name VARCHAR(120) NOT NULL,
 category VARCHAR(60) NOT NULL,
 price NUMERIC(12,2) NOT NULL CHECK (price >= 0),
 stock_quantity INTEGER NOT NULL CHECK (stock_quantity >= 0),
 reorder_level INTEGER NOT NULL CHECK (reorder_level >= 0),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 version BIGINT NOT NULL DEFAULT 0,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE stock_movements (
 operation_id UUID PRIMARY KEY,
 product_id UUID NOT NULL REFERENCES products(id),
 actor_id UUID NOT NULL REFERENCES accounts(id),
 delta INTEGER NOT NULL CHECK (delta <> 0),
 kind VARCHAR(20) NOT NULL CHECK (kind IN ('SALE','RESTOCK','CORRECTION')),
 reason VARCHAR(240) NOT NULL,
 quantity_after INTEGER NOT NULL CHECK (quantity_after >= 0),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_movements_created ON stock_movements(created_at DESC);
CREATE INDEX idx_movements_product ON stock_movements(product_id, created_at DESC);
