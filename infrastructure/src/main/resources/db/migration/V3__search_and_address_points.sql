-- Etapa 2: busca parcial de logradouro, proximidade e leitura de pontos por imóvel.

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- unaccent não é IMMUTABLE (depende do dicionário); a versão com dicionário fixo pode ser
-- usada em índice. Normaliza para busca: sem acento e minúsculo.
CREATE OR REPLACE FUNCTION search_text(value text) RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT
AS $$ SELECT lower(public.unaccent('public.unaccent'::regdictionary, value)) $$;

CREATE INDEX ix_zip_codes_street_trgm ON zip_codes USING gin (search_text(street) gin_trgm_ops);

-- address_points: coordenada como geography, sistema de origem e unicidade pelo CEP da base.
ALTER TABLE address_points
    ADD COLUMN location      geography(Point, 4326),
    ADD COLUMN source_system varchar(60);

UPDATE address_points
SET location = ST_SetSRID(ST_MakePoint(longitude::double precision, latitude::double precision), 4326)::geography
WHERE latitude IS NOT NULL AND longitude IS NOT NULL;

ALTER TABLE address_points DROP CONSTRAINT ux_ap_unique;

DELETE FROM address_points a
USING address_points b
WHERE a.zip_code_id = b.zip_code_id
  AND a.number_norm = b.number_norm
  AND a.complement_norm = b.complement_norm
  AND a.id > b.id;

DROP INDEX IF EXISTS ix_ap_postal_code;
ALTER TABLE address_points
    DROP COLUMN postal_code,
    DROP COLUMN latitude,
    DROP COLUMN longitude,
    ADD CONSTRAINT ux_address_points_number UNIQUE (zip_code_id, number_norm, complement_norm);

-- Pontos antigos sem coordenada ficam com location nula; pontos novos sempre têm coordenada.
CREATE INDEX ix_address_points_location ON address_points USING gist (location);
