ALTER TABLE consent_term DROP CONSTRAINT consent_term_type_check;
ALTER TABLE consent_term ADD CONSTRAINT consent_term_type_check
    CHECK (type IN ('DATA_USE', 'HEALTH_DATA', 'IMAGE_USE', 'MARKETING'));

CREATE TABLE health_record (
    id          uuid        PRIMARY KEY,
    client_id   uuid        NOT NULL REFERENCES client (id),
    version     integer     NOT NULL CHECK (version > 0),
    allergies   varchar(2000),
    medications varchar(2000),
    conditions  varchar(2000),
    procedures  varchar(2000),
    pregnancy   varchar(20) CHECK (pregnancy IN ('NO', 'PREGNANT', 'BREASTFEEDING')),
    care_notes  varchar(2000),
    recorded_at timestamptz NOT NULL,
    recorded_by uuid        NOT NULL REFERENCES app_user (id),
    CONSTRAINT health_record_version_key UNIQUE (client_id, version)
);

COMMENT ON TABLE health_record IS 'Dados sensíveis. Cada alteração cria outra versão, e só um pedido do cliente apaga todas';

-- Corrigir uma ficha cria outra versão. Apagar continua possível, porque o cliente pode pedir.
CREATE FUNCTION reject_health_record_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'health_record não aceita alterações';
END;
$$;

CREATE TRIGGER health_record_immutable
    BEFORE UPDATE ON health_record
    FOR EACH STATEMENT EXECUTE FUNCTION reject_health_record_change();

INSERT INTO permission (code, description, admin_only) VALUES
    ('health-record:manage', 'Ver, preencher e apagar a ficha de saúde de qualquer cliente', false),
    ('health-record:own', 'Ver e preencher a ficha de saúde dos clientes que atende', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'health-record:manage'),
    ('ADMIN', 'health-record:own'),
    ('MANAGER', 'health-record:manage'),
    ('PROFESSIONAL', 'health-record:own');
