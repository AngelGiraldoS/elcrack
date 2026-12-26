-- Guarda cuándo se usó cada token para distinguir un reintento inmediato de una reutilización tardía.
ALTER TABLE refresh_tokens ADD COLUMN consumed_at timestamptz;
-- No se sabe cuándo se usaron los anteriores: quedan fuera del margen de reintento.
UPDATE refresh_tokens SET consumed_at = now() - interval '1 day' WHERE consumed;
ALTER TABLE refresh_tokens DROP COLUMN consumed;
