CREATE EXTENSION IF NOT EXISTS unaccent;

ALTER TABLE role ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE role ALTER COLUMN version DROP DEFAULT;

ALTER TABLE permission ADD COLUMN admin_only boolean NOT NULL DEFAULT false;
ALTER TABLE permission ALTER COLUMN admin_only DROP DEFAULT;
COMMENT ON COLUMN permission.admin_only IS 'Não pode ser dada a outros perfis, porque permitiria ampliar o próprio acesso';
UPDATE permission SET admin_only = true WHERE code = 'role:manage';

-- Administrador e Cliente valem para a empresa inteira.
ALTER TABLE role_assignment ADD CONSTRAINT role_assignment_company_wide
    CHECK (role_code NOT IN ('ADMIN', 'CLIENT') OR unit_id IS NULL);
