-- Quem já estava cadastrado entra como empregado, para que nenhuma comissão fique retida sem alguém conferir.
ALTER TABLE professional ADD COLUMN bond varchar(10) NOT NULL DEFAULT 'EMPLOYEE' CHECK (bond IN ('EMPLOYEE', 'PARTNER'));
ALTER TABLE professional ALTER COLUMN bond DROP DEFAULT;
COMMENT ON COLUMN professional.bond IS 'Vínculo, que decide se a comissão é devida na conclusão ou no pagamento do cliente';

CREATE TABLE commission_rule (
    id              uuid           PRIMARY KEY,
    unit_id         uuid           REFERENCES unit (id),
    campaign_name   varchar(120),
    starts_on       date,
    ends_on         date,
    professional_id uuid           REFERENCES professional (id),
    service_id      uuid           REFERENCES service (id),
    category_id     uuid           REFERENCES service_category (id),
    type            varchar(10)    NOT NULL CHECK (type IN ('PERCENT', 'FIXED')),
    value           numeric(12, 2) NOT NULL CHECK (value >= 0),
    version         bigint         NOT NULL,
    created_at      timestamptz    NOT NULL,
    updated_at      timestamptz    NOT NULL,
    CONSTRAINT commission_rule_percent CHECK (type <> 'PERCENT' OR value <= 100),
    CONSTRAINT commission_rule_campaign CHECK (
        num_nulls(campaign_name, starts_on, ends_on) IN (0, 3) AND starts_on <= ends_on),
    CONSTRAINT commission_rule_target CHECK (
        CASE WHEN campaign_name IS NOT NULL THEN service_id IS NULL OR category_id IS NULL
             WHEN professional_id IS NULL THEN service_id IS NULL AND category_id IS NOT NULL
             ELSE category_id IS NULL END)
);

COMMENT ON TABLE commission_rule IS 'Regra de comissão. A regra de um serviço sozinho fica em service';
COMMENT ON COLUMN commission_rule.unit_id IS 'Nulo quando vale em todas as unidades';
COMMENT ON COLUMN commission_rule.campaign_name IS 'Preenchido só nas campanhas, que têm datas e vencem as demais regras';
CREATE UNIQUE INDEX commission_rule_target_key
    ON commission_rule (unit_id, professional_id, service_id, category_id) NULLS NOT DISTINCT
    WHERE campaign_name IS NULL;

CREATE TABLE commission (
    id              uuid           PRIMARY KEY,
    unit_id         uuid           NOT NULL REFERENCES unit (id),
    professional_id uuid           NOT NULL REFERENCES professional (id),
    appointment_id  uuid           NOT NULL REFERENCES appointment (id),
    sale_item_id    uuid           NOT NULL REFERENCES sale_item (id),
    service_id      uuid           NOT NULL REFERENCES service (id),
    description     varchar(120)   NOT NULL,
    performed_on    date           NOT NULL,
    bond            varchar(10)    NOT NULL CHECK (bond IN ('EMPLOYEE', 'PARTNER')),
    source          varchar(20)    CHECK (source IN
        ('CAMPAIGN', 'PROFESSIONAL_SERVICE', 'PROFESSIONAL', 'SERVICE', 'CATEGORY')),
    campaign_name   varchar(120),
    type            varchar(10)    CHECK (type IN ('PERCENT', 'FIXED')),
    value           numeric(12, 2),
    base            numeric(12, 2) NOT NULL CHECK (base >= 0),
    sale_total      numeric(12, 2) NOT NULL,
    sale_paid       numeric(12, 2) NOT NULL,
    amount          numeric(12, 2) NOT NULL CHECK (amount >= 0),
    due             numeric(12, 2) NOT NULL,
    paid_out        numeric(12, 2) NOT NULL,
    created_at      timestamptz    NOT NULL,
    CONSTRAINT commission_sale_item_key UNIQUE (sale_item_id),
    CONSTRAINT commission_applied_rule CHECK (num_nulls(source, type, value) IN (0, 3)),
    CONSTRAINT commission_without_rule CHECK (source IS NOT NULL OR amount = 0),
    CONSTRAINT commission_due CHECK (due BETWEEN 0 AND amount)
);

COMMENT ON TABLE commission IS 'Comissão de um serviço concluído, com a regra que valia no dia';
COMMENT ON COLUMN commission.source IS 'De onde veio a regra. Nulo quando não havia nenhuma';
COMMENT ON COLUMN commission.due IS 'Parte já devida. Para parceiro, na proporção do que o cliente pagou';
COMMENT ON COLUMN commission.paid_out IS 'Já pago ao profissional. Maior que due quando um estorno será descontado';
CREATE INDEX commission_unit_idx ON commission (unit_id, performed_on);
CREATE INDEX commission_professional_idx ON commission (professional_id, performed_on);
CREATE INDEX commission_appointment_idx ON commission (appointment_id);

CREATE FUNCTION protect_commission() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.unit_id, NEW.professional_id, NEW.appointment_id, NEW.sale_item_id, NEW.service_id,
        NEW.description, NEW.performed_on, NEW.bond, NEW.created_at)
        IS DISTINCT FROM
       (OLD.id, OLD.unit_id, OLD.professional_id, OLD.appointment_id, OLD.sale_item_id, OLD.service_id,
        OLD.description, OLD.performed_on, OLD.bond, OLD.created_at)
        OR (OLD.source IS NOT NULL
            AND (NEW.source, NEW.campaign_name, NEW.type, NEW.value)
                IS DISTINCT FROM (OLD.source, OLD.campaign_name, OLD.type, OLD.value))
    THEN
        RAISE EXCEPTION 'commission não aceita mudar o serviço nem a regra aplicada';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER commission_recorded_values
    BEFORE UPDATE ON commission
    FOR EACH ROW EXECUTE FUNCTION protect_commission();

CREATE TRIGGER commission_not_deletable
    BEFORE DELETE OR TRUNCATE ON commission
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TABLE commission_payout (
    id              uuid           PRIMARY KEY,
    unit_id         uuid           NOT NULL REFERENCES unit (id),
    professional_id uuid           NOT NULL REFERENCES professional (id),
    until           date           NOT NULL,
    paid_on         date           NOT NULL,
    amount          numeric(12, 2) NOT NULL CHECK (amount > 0),
    note            varchar(300),
    created_at      timestamptz    NOT NULL,
    created_by      uuid           NOT NULL REFERENCES app_user (id),
    reversed_at     timestamptz,
    reversed_by     uuid           REFERENCES app_user (id),
    reversal_reason varchar(300),
    CONSTRAINT commission_payout_reversal CHECK (
        num_nulls(reversed_at, reversed_by, reversal_reason) IN (0, 3))
);

COMMENT ON TABLE commission_payout IS 'Pagamento de comissões a um profissional. Desfazer guarda o registro e devolve as comissões à lista';
CREATE INDEX commission_payout_unit_idx ON commission_payout (unit_id, paid_on);
CREATE INDEX commission_payout_professional_idx ON commission_payout (professional_id, paid_on);

CREATE FUNCTION protect_commission_payout() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.reversed_at IS NOT NULL
        OR (NEW.id, NEW.unit_id, NEW.professional_id, NEW.until, NEW.paid_on, NEW.amount, NEW.note, NEW.created_at,
            NEW.created_by)
            IS DISTINCT FROM
           (OLD.id, OLD.unit_id, OLD.professional_id, OLD.until, OLD.paid_on, OLD.amount, OLD.note, OLD.created_at,
            OLD.created_by)
    THEN
        RAISE EXCEPTION 'commission_payout só aceita ser desfeito, uma vez';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER commission_payout_recorded_values
    BEFORE UPDATE ON commission_payout
    FOR EACH ROW EXECUTE FUNCTION protect_commission_payout();

CREATE TRIGGER commission_payout_not_deletable
    BEFORE DELETE OR TRUNCATE ON commission_payout
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TABLE commission_payout_item (
    payout_id     uuid           NOT NULL REFERENCES commission_payout (id),
    commission_id uuid           NOT NULL REFERENCES commission (id),
    amount        numeric(12, 2) NOT NULL CHECK (amount <> 0),
    PRIMARY KEY (payout_id, commission_id)
);

COMMENT ON COLUMN commission_payout_item.amount IS 'Negativo quando desconta um valor que o cliente recebeu de volta';
CREATE INDEX commission_payout_item_commission_idx ON commission_payout_item (commission_id);

CREATE TRIGGER commission_payout_item_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON commission_payout_item
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

INSERT INTO permission (code, description, admin_only) VALUES
    ('commission:manage', 'Definir as regras e pagar as comissões', false),
    ('commission:own', 'Ver as próprias comissões', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'commission:manage'),
    ('ADMIN', 'commission:own'),
    ('MANAGER', 'commission:manage'),
    ('PROFESSIONAL', 'commission:own');
