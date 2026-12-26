-- Buscar "audifonos" debe encontrar "Audífonos". unaccent() no es IMMUTABLE porque su diccionario podría
-- cambiar; al fijarlo en esta función, PostgreSQL permite usarla en un índice.
CREATE EXTENSION IF NOT EXISTS unaccent;
CREATE FUNCTION search_text(value text) RETURNS text
    LANGUAGE sql IMMUTABLE STRICT PARALLEL SAFE
    AS $$ SELECT lower(public.unaccent('public.unaccent'::regdictionary, value)) $$;
DROP INDEX idx_products_name;
CREATE INDEX idx_products_name ON products USING gin (search_text(name) gin_trgm_ops);

-- Detecta que un producto cambió mientras alguien lo editaba.
ALTER TABLE products ADD COLUMN version bigint NOT NULL DEFAULT 0;
