CREATE TABLE unit_image (
    id         uuid        PRIMARY KEY,
    unit_id    uuid        REFERENCES unit (id),
    content    bytea       NOT NULL CONSTRAINT unit_image_size CHECK (length(content) <= 2097152),
    created_at timestamptz NOT NULL,
    CONSTRAINT unit_image_unit_key UNIQUE NULLS NOT DISTINCT (unit_id)
);

COMMENT ON TABLE unit_image IS 'Imagem mostrada no topo e no fundo das páginas. Uma troca cria outro id, para o navegador buscar a nova';
COMMENT ON COLUMN unit_image.unit_id IS 'Nulo na imagem da empresa, usada pelas unidades sem imagem própria';
