CREATE TABLE package_template (
    id            uuid         PRIMARY KEY,
    name          citext       NOT NULL CHECK (length(name) <= 80),
    validity_days integer      NOT NULL CHECK (validity_days BETWEEN 1 AND 1825),
    active        boolean      NOT NULL,
    version       bigint       NOT NULL,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    CONSTRAINT package_template_name_key UNIQUE (name)
);

COMMENT ON TABLE package_template IS 'Pacote de sessões que o estabelecimento oferece';

CREATE TABLE template_item (
    id          uuid           PRIMARY KEY,
    template_id uuid           NOT NULL REFERENCES package_template (id),
    position    integer        NOT NULL,
    service_id  uuid           NOT NULL REFERENCES service (id),
    sessions    integer        NOT NULL CHECK (sessions BETWEEN 1 AND 100),
    price       numeric(12, 2) NOT NULL CHECK (price >= 0)
);

COMMENT ON COLUMN template_item.price IS 'Preço de todas as sessões do serviço, e não de uma';
CREATE INDEX template_item_template_idx ON template_item (template_id);

CREATE TABLE client_package (
    id                  uuid         PRIMARY KEY,
    unit_id             uuid         NOT NULL REFERENCES unit (id),
    client_id           uuid         NOT NULL REFERENCES client (id),
    template_id         uuid         NOT NULL REFERENCES package_template (id),
    request_id          uuid         NOT NULL,
    name                varchar(80)  NOT NULL,
    sold_on             date         NOT NULL,
    sold_by             uuid         NOT NULL REFERENCES app_user (id),
    expires_on          date         NOT NULL,
    cancelled_at        timestamptz,
    cancelled_by        uuid         REFERENCES app_user (id),
    cancellation_reason varchar(300),
    version             bigint       NOT NULL,
    created_at          timestamptz  NOT NULL,
    updated_at          timestamptz  NOT NULL,
    CONSTRAINT client_package_request_key UNIQUE (request_id),
    CONSTRAINT client_package_validity CHECK (expires_on >= sold_on),
    CONSTRAINT client_package_cancellation CHECK (
        num_nulls(cancelled_at, cancelled_by, cancellation_reason) IN (0, 3))
);

COMMENT ON TABLE client_package IS 'Pacote vendido a um cliente, com o conteúdo do dia da venda. Vale em todas as unidades';
COMMENT ON COLUMN client_package.unit_id IS 'Unidade que vendeu e que recebe o pagamento';
COMMENT ON COLUMN client_package.expires_on IS 'Último dia em que uma sessão pode ser usada';
CREATE INDEX client_package_client_idx ON client_package (client_id, expires_on);
CREATE INDEX client_package_unit_idx ON client_package (unit_id, sold_on);

CREATE TABLE package_item (
    id          uuid         PRIMARY KEY,
    package_id  uuid         NOT NULL REFERENCES client_package (id),
    position    integer      NOT NULL,
    service_id  uuid         NOT NULL REFERENCES service (id),
    description varchar(120) NOT NULL,
    sessions    integer      NOT NULL CHECK (sessions > 0),
    used        integer      NOT NULL,
    CONSTRAINT package_item_service_key UNIQUE (package_id, service_id),
    CONSTRAINT package_item_used CHECK (used BETWEEN 0 AND sessions)
);

COMMENT ON COLUMN package_item.description IS 'Nome do serviço no dia da venda';

CREATE TABLE package_extension (
    id          uuid         PRIMARY KEY,
    package_id  uuid         NOT NULL REFERENCES client_package (id),
    from_day    date         NOT NULL,
    to_day      date         NOT NULL CHECK (to_day > from_day),
    reason      varchar(300) NOT NULL,
    extended_at timestamptz  NOT NULL,
    extended_by uuid         NOT NULL REFERENCES app_user (id)
);

COMMENT ON TABLE package_extension IS 'Prorrogações da validade de um pacote';
CREATE INDEX package_extension_package_idx ON package_extension (package_id);

CREATE TABLE package_session (
    id              uuid           PRIMARY KEY,
    package_id      uuid           NOT NULL REFERENCES client_package (id),
    item_id         uuid           NOT NULL REFERENCES package_item (id),
    number          integer        NOT NULL CHECK (number > 0),
    appointment_id  uuid           NOT NULL REFERENCES appointment (id),
    unit_id         uuid           NOT NULL REFERENCES unit (id),
    service_id      uuid           NOT NULL REFERENCES service (id),
    professional_id uuid           NOT NULL REFERENCES professional (id),
    used_on         date           NOT NULL,
    value           numeric(12, 2) NOT NULL CHECK (value >= 0),
    created_at      timestamptz    NOT NULL,
    CONSTRAINT package_session_number_key UNIQUE (item_id, number)
);

COMMENT ON TABLE package_session IS 'Sessão usada em um atendimento, que por isso não entra na conta dele';
COMMENT ON COLUMN package_session.unit_id IS 'Unidade do atendimento, que pode não ser a da venda';
COMMENT ON COLUMN package_session.value IS 'Parte da sessão no preço do pacote. Só muda quando um desconto é dado depois';
CREATE INDEX package_session_package_idx ON package_session (package_id);
CREATE INDEX package_session_appointment_idx ON package_session (appointment_id);
CREATE INDEX package_session_unit_idx ON package_session (unit_id, used_on);

CREATE FUNCTION protect_package_session() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.package_id, NEW.item_id, NEW.number, NEW.appointment_id, NEW.unit_id, NEW.service_id,
        NEW.professional_id, NEW.used_on, NEW.created_at)
        IS DISTINCT FROM
       (OLD.id, OLD.package_id, OLD.item_id, OLD.number, OLD.appointment_id, OLD.unit_id, OLD.service_id,
        OLD.professional_id, OLD.used_on, OLD.created_at)
    THEN
        RAISE EXCEPTION 'package_session só aceita mudança de valor';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER package_session_recorded_values
    BEFORE UPDATE ON package_session
    FOR EACH ROW EXECUTE FUNCTION protect_package_session();

CREATE TRIGGER package_session_not_deletable
    BEFORE DELETE OR TRUNCATE ON package_session
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TRIGGER client_package_not_deletable
    BEFORE DELETE OR TRUNCATE ON client_package
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TRIGGER package_extension_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON package_extension
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

-- A venda de um pacote usa a mesma conta dos atendimentos, sem profissional.
ALTER TABLE sale ALTER COLUMN appointment_id DROP NOT NULL;
ALTER TABLE sale ADD COLUMN package_id uuid REFERENCES client_package (id);
ALTER TABLE sale ADD COLUMN cancelled numeric(12, 2) NOT NULL DEFAULT 0 CHECK (cancelled >= 0);
ALTER TABLE sale ALTER COLUMN cancelled DROP DEFAULT;
ALTER TABLE sale ADD CONSTRAINT sale_package_key UNIQUE (package_id);
ALTER TABLE sale ADD CONSTRAINT sale_origin CHECK (num_nonnulls(appointment_id, package_id) = 1);
COMMENT ON TABLE sale IS 'Conta de um atendimento, aberta na chegada do cliente, ou de um pacote, aberta na venda';
COMMENT ON COLUMN sale.total IS 'Soma dos serviços, já com os descontos e sem o que foi cancelado';
COMMENT ON COLUMN sale.cancelled IS 'Valor das sessões não usadas de um pacote cancelado';
ALTER TABLE sale_item ALTER COLUMN professional_id DROP NOT NULL;
ALTER TABLE sale_item ALTER COLUMN description TYPE varchar(160);

ALTER TABLE refund ADD COLUMN credited boolean NOT NULL DEFAULT false;
ALTER TABLE refund ALTER COLUMN credited DROP DEFAULT;
COMMENT ON COLUMN refund.credited IS 'Se virou crédito do cliente, em vez de voltar pela forma do pagamento';

ALTER TABLE commission ALTER COLUMN sale_item_id DROP NOT NULL;
ALTER TABLE commission ALTER COLUMN description TYPE varchar(160);
ALTER TABLE commission ADD COLUMN package_session_id uuid REFERENCES package_session (id);
ALTER TABLE commission ADD CONSTRAINT commission_package_session_key UNIQUE (package_session_id);
ALTER TABLE commission ADD CONSTRAINT commission_origin CHECK (num_nonnulls(sale_item_id, package_session_id) = 1);
COMMENT ON COLUMN commission.sale_total IS 'Total da conta do atendimento ou do pacote';

CREATE OR REPLACE FUNCTION protect_commission() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.unit_id, NEW.professional_id, NEW.appointment_id, NEW.sale_item_id, NEW.package_session_id,
        NEW.service_id, NEW.description, NEW.performed_on, NEW.bond, NEW.created_at)
        IS DISTINCT FROM
       (OLD.id, OLD.unit_id, OLD.professional_id, OLD.appointment_id, OLD.sale_item_id, OLD.package_session_id,
        OLD.service_id, OLD.description, OLD.performed_on, OLD.bond, OLD.created_at)
        OR (OLD.source IS NOT NULL
            AND (NEW.source, NEW.campaign_name, NEW.type, NEW.value)
                IS DISTINCT FROM (OLD.source, OLD.campaign_name, OLD.type, OLD.value))
    THEN
        RAISE EXCEPTION 'commission não aceita mudar o serviço nem a regra aplicada';
    END IF;
    RETURN NEW;
END;
$$;

INSERT INTO permission (code, description, admin_only) VALUES
    ('package:sell', 'Ver e vender pacotes', false),
    ('package:manage', 'Cadastrar, prorrogar e cancelar pacotes', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'package:sell'),
    ('ADMIN', 'package:manage'),
    ('MANAGER', 'package:sell'),
    ('MANAGER', 'package:manage'),
    ('RECEPTIONIST', 'package:sell');
