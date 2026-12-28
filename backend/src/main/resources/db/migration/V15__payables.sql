CREATE TABLE supplier (
    id         uuid         PRIMARY KEY,
    name       citext       NOT NULL CONSTRAINT supplier_name_length CHECK (length(name) BETWEEN 1 AND 120),
    document   varchar(20),
    phone      varchar(20),
    email      varchar(254),
    notes      varchar(500),
    active     boolean      NOT NULL,
    version    bigint       NOT NULL,
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL,
    CONSTRAINT supplier_name_key UNIQUE (name)
);

COMMENT ON COLUMN supplier.document IS 'CNPJ ou CPF, como a pessoa digitou';

CREATE TABLE expense_category (
    id         uuid        PRIMARY KEY,
    name       citext      NOT NULL CONSTRAINT expense_category_name_length CHECK (length(name) BETWEEN 1 AND 80),
    kind       varchar(10) NOT NULL CHECK (kind IN ('FIXED', 'VARIABLE')),
    active     boolean     NOT NULL,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT expense_category_name_key UNIQUE (name)
);

COMMENT ON COLUMN expense_category.kind IS 'VARIABLE quando cresce com os atendimentos, como produtos';

-- Ponto de partida, que o estabelecimento pode mudar.
INSERT INTO expense_category (id, name, kind, active, version, created_at, updated_at)
SELECT uuidv7(), name, kind, true, 0, now(), now()
FROM (VALUES ('Aluguel', 'FIXED'), ('Energia', 'FIXED'), ('Água', 'FIXED'), ('Internet', 'FIXED'),
             ('Produtos', 'VARIABLE'), ('Outras despesas', 'FIXED')) AS initial (name, kind);

CREATE TABLE payable (
    id                  uuid           PRIMARY KEY,
    unit_id             uuid           NOT NULL REFERENCES unit (id),
    category_id         uuid           NOT NULL REFERENCES expense_category (id),
    supplier_id         uuid           REFERENCES supplier (id),
    description         varchar(120)   NOT NULL,
    notes               varchar(500),
    amount              numeric(12, 2) NOT NULL CHECK (amount > 0),
    due_on              date           NOT NULL,
    reference_month     date           NOT NULL CHECK (extract(day FROM reference_month) = 1),
    series_id           uuid,
    series_position     integer        NOT NULL,
    series_size         integer        NOT NULL,
    status              varchar(10)    NOT NULL CHECK (status IN ('OPEN', 'PAID', 'CANCELLED')),
    cancellation_reason varchar(300),
    version             bigint         NOT NULL,
    created_at          timestamptz    NOT NULL,
    updated_at          timestamptz    NOT NULL,
    CONSTRAINT payable_series CHECK (
        series_position BETWEEN 1 AND series_size AND (series_id IS NULL) = (series_size = 1)),
    CONSTRAINT payable_cancelled CHECK ((status = 'CANCELLED') = (cancellation_reason IS NOT NULL))
);

COMMENT ON TABLE payable IS 'Conta a pagar';
COMMENT ON COLUMN payable.reference_month IS 'Mês a que a despesa pertence, que pode não ser o do vencimento';
COMMENT ON COLUMN payable.series_id IS 'Liga as contas criadas juntas, uma por mês';
CREATE INDEX payable_unit_idx ON payable (unit_id, status, due_on);
CREATE INDEX payable_series_idx ON payable (series_id);
CREATE INDEX payable_supplier_idx ON payable (supplier_id);
CREATE INDEX payable_category_idx ON payable (category_id);

-- Paga ou cancelada, a conta não muda. Uma conta paga só reabre quando o pagamento é desfeito.
CREATE FUNCTION protect_payable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.status = 'CANCELLED'
        OR (NEW.id, NEW.unit_id, NEW.series_id, NEW.series_position, NEW.series_size, NEW.created_at)
            IS DISTINCT FROM (OLD.id, OLD.unit_id, OLD.series_id, OLD.series_position, OLD.series_size, OLD.created_at)
        OR (OLD.status = 'PAID'
            AND (NEW.status <> 'OPEN'
                OR (NEW.category_id, NEW.supplier_id, NEW.description, NEW.notes, NEW.amount, NEW.due_on,
                    NEW.reference_month)
                    IS DISTINCT FROM
                   (OLD.category_id, OLD.supplier_id, OLD.description, OLD.notes, OLD.amount, OLD.due_on,
                    OLD.reference_month)))
    THEN
        RAISE EXCEPTION 'payable paga ou cancelada não aceita mudanças';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER payable_recorded_values
    BEFORE UPDATE ON payable
    FOR EACH ROW EXECUTE FUNCTION protect_payable();

CREATE TRIGGER payable_not_deletable
    BEFORE DELETE OR TRUNCATE ON payable
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TABLE payable_payment (
    id              uuid           PRIMARY KEY,
    payable_id      uuid           NOT NULL REFERENCES payable (id),
    method          varchar(20)    NOT NULL CHECK (method IN
        ('PIX', 'BANK_SLIP', 'BANK_TRANSFER', 'DIRECT_DEBIT', 'CASH', 'DEBIT_CARD', 'CREDIT_CARD')),
    amount          numeric(12, 2) NOT NULL CHECK (amount > 0),
    paid_on         date           NOT NULL,
    created_at      timestamptz    NOT NULL,
    created_by      uuid           NOT NULL REFERENCES app_user (id),
    reversed_at     timestamptz,
    reversed_by     uuid           REFERENCES app_user (id),
    reversal_reason varchar(300),
    CONSTRAINT payable_payment_reversal CHECK (num_nulls(reversed_at, reversed_by, reversal_reason) IN (0, 3))
);

COMMENT ON TABLE payable_payment IS 'Pagamento de uma conta. Desfazer guarda o registro e reabre a conta';
COMMENT ON COLUMN payable_payment.amount IS 'O que foi pago, já com juros ou desconto';
CREATE UNIQUE INDEX payable_payment_current_key ON payable_payment (payable_id) WHERE reversed_at IS NULL;
CREATE INDEX payable_payment_payable_idx ON payable_payment (payable_id);
CREATE INDEX payable_payment_day_idx ON payable_payment (paid_on);

CREATE FUNCTION protect_payable_payment() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.reversed_at IS NOT NULL
        OR (NEW.id, NEW.payable_id, NEW.method, NEW.amount, NEW.paid_on, NEW.created_at, NEW.created_by)
            IS DISTINCT FROM
           (OLD.id, OLD.payable_id, OLD.method, OLD.amount, OLD.paid_on, OLD.created_at, OLD.created_by)
    THEN
        RAISE EXCEPTION 'payable_payment só aceita ser desfeito, uma vez';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER payable_payment_recorded_values
    BEFORE UPDATE ON payable_payment
    FOR EACH ROW EXECUTE FUNCTION protect_payable_payment();

CREATE TRIGGER payable_payment_not_deletable
    BEFORE DELETE OR TRUNCATE ON payable_payment
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

INSERT INTO permission (code, description, admin_only) VALUES
    ('payable:manage', 'Cadastrar fornecedores e registrar e pagar as despesas', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'payable:manage'),
    ('MANAGER', 'payable:manage');
