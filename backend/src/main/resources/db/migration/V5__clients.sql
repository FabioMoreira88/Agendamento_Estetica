CREATE TABLE client (
    id                  uuid          PRIMARY KEY,
    name                varchar(120)  NOT NULL,
    cpf                 varchar(11)   CONSTRAINT client_cpf_digits CHECK (cpf ~ '^[0-9]{11}$'),
    phone               varchar(20),
    phone_digits        varchar(20),
    whatsapp            varchar(20),
    whatsapp_digits     varchar(20),
    email               varchar(254),
    birth_date          date,
    address_postal_code varchar(9),
    address_street      varchar(200),
    address_number      varchar(20),
    address_complement  varchar(100),
    address_district    varchar(100),
    address_city        varchar(100),
    address_state       varchar(2),
    preferences         varchar(2000),
    notes               varchar(2000),
    active              boolean       NOT NULL,
    version             bigint        NOT NULL,
    created_at          timestamptz   NOT NULL,
    updated_at          timestamptz   NOT NULL,
    CONSTRAINT client_cpf_key UNIQUE (cpf)
);

COMMENT ON TABLE client IS 'Cadastro único na empresa, compartilhado entre as unidades';
COMMENT ON COLUMN client.phone_digits IS 'Só os números, com DDD e sem o 55, para busca e aviso de repetição';
CREATE INDEX client_name_idx ON client (name, id);
CREATE INDEX client_phone_idx ON client (phone_digits);
CREATE INDEX client_whatsapp_idx ON client (whatsapp_digits);

CREATE TABLE consent_term (
    id           uuid        PRIMARY KEY,
    type         varchar(20) NOT NULL CHECK (type IN ('DATA_USE', 'IMAGE_USE', 'MARKETING')),
    version      integer     NOT NULL CHECK (version > 0),
    body         text        NOT NULL,
    published_at timestamptz NOT NULL,
    published_by uuid        NOT NULL REFERENCES app_user (id),
    CONSTRAINT consent_term_version_key UNIQUE (type, version),
    CONSTRAINT consent_term_type_key UNIQUE (id, type)
);

COMMENT ON TABLE consent_term IS 'Textos aceitos pelos clientes. Uma mudança no texto cria outra versão';

CREATE TABLE client_consent (
    id         uuid        PRIMARY KEY,
    client_id  uuid        NOT NULL REFERENCES client (id),
    type       varchar(20) NOT NULL,
    term_id    uuid        NOT NULL,
    granted_at timestamptz NOT NULL,
    granted_by uuid        NOT NULL REFERENCES app_user (id),
    revoked_at timestamptz,
    revoked_by uuid        REFERENCES app_user (id),
    FOREIGN KEY (term_id, type) REFERENCES consent_term (id, type),
    CONSTRAINT client_consent_revocation CHECK ((revoked_at IS NULL) = (revoked_by IS NULL))
);

CREATE INDEX client_consent_client_idx ON client_consent (client_id, granted_at DESC);
CREATE UNIQUE INDEX client_consent_active_key ON client_consent (client_id, type) WHERE revoked_at IS NULL;

-- O texto aceito é a prova do consentimento, então nunca muda.
CREATE FUNCTION reject_consent_term_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'consent_term só aceita inclusões';
END;
$$;

CREATE TRIGGER consent_term_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON consent_term
    FOR EACH STATEMENT EXECUTE FUNCTION reject_consent_term_change();

INSERT INTO permission (code, description, admin_only) VALUES
    ('client:read', 'Ver clientes', false),
    ('client:manage', 'Cadastrar e editar clientes', false),
    ('consent-term:manage', 'Publicar termos de consentimento', false);

INSERT INTO role_permission (role_code, permission_code)
SELECT 'ADMIN', code FROM permission WHERE code IN ('client:read', 'client:manage', 'consent-term:manage')
UNION ALL
SELECT role, code
FROM (VALUES ('MANAGER'), ('RECEPTIONIST')) AS roles (role)
CROSS JOIN (VALUES ('client:read'), ('client:manage')) AS codes (code);
