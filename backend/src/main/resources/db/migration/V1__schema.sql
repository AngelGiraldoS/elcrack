CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- email_cipher y full_name_cipher van cifrados; email_index es un HMAC para buscar por igualdad.
CREATE TABLE users (
    id               uuid        PRIMARY KEY,
    email_cipher     text        NOT NULL,
    email_index      char(64)    NOT NULL UNIQUE,
    full_name_cipher text        NOT NULL,
    password_hash    text        NOT NULL,
    role             varchar(20) NOT NULL CHECK (role IN ('CUSTOMER', 'ADMIN')),
    failed_attempts  integer     NOT NULL DEFAULT 0,
    locked_until     timestamptz,
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL
);

CREATE TABLE refresh_tokens (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    family_id  uuid        NOT NULL,
    token_hash char(64)    NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    consumed   boolean     NOT NULL DEFAULT false
);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens (expires_at);

-- Herencia JOINED: atributos comunes aquí, los de cada tipo en su tabla.
CREATE TABLE products (
    id          uuid           PRIMARY KEY,
    name        varchar(120)   NOT NULL,
    description varchar(2000)  NOT NULL,
    category    varchar(20)    NOT NULL,
    price       numeric(12, 2) NOT NULL CHECK (price > 0),
    active      boolean        NOT NULL DEFAULT true,
    created_at  timestamptz    NOT NULL,
    updated_at  timestamptz    NOT NULL
);
CREATE INDEX idx_products_name ON products USING gin (lower(name) gin_trgm_ops);
CREATE INDEX idx_products_category_price ON products (category, price) WHERE active;

CREATE TABLE physical_products (
    id           uuid    PRIMARY KEY REFERENCES products (id),
    stock        integer NOT NULL CHECK (stock >= 0),
    weight_grams integer NOT NULL CHECK (weight_grams > 0)
);

CREATE TABLE digital_products (
    id               uuid    PRIMARY KEY REFERENCES products (id),
    download_size_mb integer NOT NULL CHECK (download_size_mb > 0)
);

CREATE TABLE orders (
    id                 uuid        PRIMARY KEY,
    user_id            uuid        NOT NULL REFERENCES users (id),
    idempotency_key    uuid        NOT NULL,
    recipient_cipher   text        NOT NULL,
    street_cipher      text        NOT NULL,
    city_cipher        text        NOT NULL,
    postal_code_cipher text        NOT NULL,
    country_cipher     text        NOT NULL,
    placed_at          timestamptz NOT NULL,
    created_at         timestamptz NOT NULL,
    updated_at         timestamptz NOT NULL,
    CONSTRAINT uq_orders_user_idempotency UNIQUE (user_id, idempotency_key)
);
CREATE INDEX idx_orders_user_placed ON orders (user_id, placed_at DESC);

CREATE TABLE order_items (
    id           uuid           PRIMARY KEY,
    order_id     uuid           NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id   uuid           NOT NULL REFERENCES products (id),
    product_name varchar(120)   NOT NULL,
    unit_price   numeric(12, 2) NOT NULL,
    quantity     integer        NOT NULL CHECK (quantity > 0),
    UNIQUE (order_id, product_id)
);
CREATE INDEX idx_order_items_product ON order_items (product_id);
