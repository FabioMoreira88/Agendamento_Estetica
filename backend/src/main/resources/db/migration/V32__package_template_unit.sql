-- Cada unidade passa a organizar os pacotes que oferece. Os modelos valiam em todas, então cada unidade fica com
-- uma cópia de cada um, e nenhuma perde o que já oferecia.
ALTER TABLE package_template ADD COLUMN unit_id uuid REFERENCES unit (id);
ALTER TABLE package_template DROP CONSTRAINT package_template_name_key;

CREATE TEMPORARY TABLE template_copy ON COMMIT DROP AS
SELECT t.id AS source_id,
       u.id AS unit_id,
       -- O modelo original fica com a unidade mais antiga.
       CASE WHEN row_number() OVER (PARTITION BY t.id ORDER BY u.created_at, u.id) = 1
            THEN t.id ELSE gen_random_uuid() END AS id
FROM package_template t CROSS JOIN unit u;

UPDATE package_template t SET unit_id = c.unit_id FROM template_copy c WHERE c.id = t.id;

INSERT INTO package_template (id, unit_id, name, validity_days, active, version, created_at, updated_at)
SELECT c.id, c.unit_id, t.name, t.validity_days, t.active, 0, t.created_at, t.updated_at
FROM template_copy c JOIN package_template t ON t.id = c.source_id
WHERE c.id <> c.source_id;

INSERT INTO template_item (id, template_id, position, service_id, sessions, price)
SELECT gen_random_uuid(), c.id, i.position, i.service_id, i.sessions, i.price
FROM template_copy c JOIN template_item i ON i.template_id = c.source_id
WHERE c.id <> c.source_id;

-- Um pacote vendido aponta para o modelo da unidade que o vendeu, para ser renovado nela.
UPDATE client_package p SET template_id = c.id
FROM template_copy c
WHERE c.source_id = p.template_id AND c.unit_id = p.unit_id AND c.id <> p.template_id;

-- Sem nenhuma unidade, nada pôde ser vendido, e os modelos não teriam dono.
DELETE FROM template_item WHERE template_id IN (SELECT id FROM package_template WHERE unit_id IS NULL);
DELETE FROM package_template WHERE unit_id IS NULL;

ALTER TABLE package_template ALTER COLUMN unit_id SET NOT NULL;
ALTER TABLE package_template ADD CONSTRAINT package_template_name_key UNIQUE (unit_id, name);

COMMENT ON TABLE package_template IS 'Pacote de sessões que uma unidade oferece';
COMMENT ON TABLE client_package IS 'Pacote vendido a um cliente, com o conteúdo do dia da venda. Só cobre atendimentos na unidade que vendeu';
