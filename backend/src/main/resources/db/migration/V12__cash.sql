CREATE TABLE cash_session (
    id                uuid           PRIMARY KEY,
    unit_id           uuid           NOT NULL REFERENCES unit (id),
    opening_amount    numeric(12, 2) NOT NULL CHECK (opening_amount >= 0),
    opened_at         timestamptz    NOT NULL,
    opened_by         uuid           NOT NULL REFERENCES app_user (id),
    counted_amount    numeric(12, 2) CHECK (counted_amount >= 0),
    expected_amount   numeric(12, 2) CHECK (expected_amount >= 0),
    closed_at         timestamptz,
    closed_by         uuid           REFERENCES app_user (id),
    difference_reason varchar(300),
    justified_by      uuid           REFERENCES app_user (id),
    version           bigint         NOT NULL,
    created_at        timestamptz    NOT NULL,
    updated_at        timestamptz    NOT NULL,
    CONSTRAINT cash_session_closed CHECK (
        num_nulls(counted_amount, expected_amount, closed_at, closed_by) IN (0, 4)),
    CONSTRAINT cash_session_justified CHECK (
        (difference_reason IS NULL) = (justified_by IS NULL)
        AND (difference_reason IS NULL OR counted_amount <> expected_amount))
);

COMMENT ON TABLE cash_session IS 'Caixa de uma unidade, da abertura ao fechamento';
COMMENT ON COLUMN cash_session.counted_amount IS 'Dinheiro contado no fechamento, antes de a pessoa ver o esperado';
COMMENT ON COLUMN cash_session.expected_amount IS 'Troco inicial mais as entradas e menos as saídas em dinheiro';
CREATE UNIQUE INDEX cash_session_open_key ON cash_session (unit_id) WHERE closed_at IS NULL;
CREATE INDEX cash_session_unit_idx ON cash_session (unit_id, opened_at);

-- Depois do fechamento, só entra a justificativa da diferença, uma única vez.
CREATE FUNCTION protect_cash_session() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.unit_id, NEW.opening_amount, NEW.opened_at, NEW.opened_by)
        IS DISTINCT FROM (OLD.id, OLD.unit_id, OLD.opening_amount, OLD.opened_at, OLD.opened_by)
        OR (OLD.closed_at IS NOT NULL
            AND (NEW.counted_amount, NEW.expected_amount, NEW.closed_at, NEW.closed_by)
                IS DISTINCT FROM (OLD.counted_amount, OLD.expected_amount, OLD.closed_at, OLD.closed_by))
        OR (OLD.difference_reason IS NOT NULL
            AND (NEW.difference_reason, NEW.justified_by)
                IS DISTINCT FROM (OLD.difference_reason, OLD.justified_by))
    THEN
        RAISE EXCEPTION 'cash_session não aceita mudar o que já foi registrado';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER cash_session_recorded_values
    BEFORE UPDATE ON cash_session
    FOR EACH ROW EXECUTE FUNCTION protect_cash_session();

CREATE TRIGGER cash_session_not_deletable
    BEFORE DELETE OR TRUNCATE ON cash_session
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TABLE money_movement (
    id          uuid           PRIMARY KEY,
    unit_id     uuid           NOT NULL REFERENCES unit (id),
    session_id  uuid           REFERENCES cash_session (id),
    type        varchar(20)    NOT NULL CHECK (type IN
        ('SALE_PAYMENT', 'SALE_REFUND', 'DEPOSIT', 'CREDIT_PAYOUT', 'SUPPLY', 'WITHDRAWAL')),
    method      varchar(20)    NOT NULL CHECK (method IN
        ('CASH', 'PIX', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'PAYMENT_LINK')),
    amount      numeric(12, 2) NOT NULL,
    source_id   uuid           NOT NULL,
    subject_id  uuid,
    reason      varchar(300),
    occurred_at timestamptz    NOT NULL,
    actor_id    uuid           NOT NULL REFERENCES app_user (id),
    CONSTRAINT money_movement_source_key UNIQUE (type, source_id),
    CONSTRAINT money_movement_direction CHECK (
        CASE WHEN type IN ('SALE_PAYMENT', 'DEPOSIT', 'SUPPLY') THEN amount > 0 ELSE amount < 0 END),
    CONSTRAINT money_movement_drawer CHECK (
        CASE WHEN type IN ('SUPPLY', 'WITHDRAWAL')
            THEN method = 'CASH' AND session_id IS NOT NULL AND reason IS NOT NULL
            ELSE subject_id IS NOT NULL
        END)
);

COMMENT ON TABLE money_movement IS 'Todo dinheiro que entrou ou saiu de uma unidade';
COMMENT ON COLUMN money_movement.session_id IS 'Caixa aberto na hora. Nulo no que não é dinheiro e foi registrado sem caixa aberto, e no que é anterior ao caixa';
COMMENT ON COLUMN money_movement.amount IS 'Negativo quando sai';
COMMENT ON COLUMN money_movement.source_id IS 'O pagamento, estorno, sinal ou lançamento de crédito. Na sangria e no suprimento, o código do pedido';
COMMENT ON COLUMN money_movement.subject_id IS 'A conta, o agendamento ou o cliente, conforme o tipo';
CREATE INDEX money_movement_session_idx ON money_movement (session_id, occurred_at);
CREATE INDEX money_movement_unit_idx ON money_movement (unit_id, occurred_at);

-- O que foi recebido e devolvido antes de existir o caixa.
INSERT INTO money_movement (id, unit_id, type, method, amount, source_id, subject_id, occurred_at, actor_id)
SELECT uuidv7(), s.unit_id, 'SALE_PAYMENT', p.method, p.amount, p.id, s.id, p.received_at, p.received_by
FROM payment p JOIN sale s ON s.id = p.sale_id
WHERE p.method NOT IN ('DEPOSIT', 'CLIENT_CREDIT')
UNION ALL
SELECT uuidv7(), s.unit_id, 'SALE_REFUND', p.method, -r.amount, r.id, s.id, r.refunded_at, r.refunded_by
FROM refund r JOIN payment p ON p.id = r.payment_id JOIN sale s ON s.id = p.sale_id
WHERE p.method NOT IN ('DEPOSIT', 'CLIENT_CREDIT')
UNION ALL
SELECT uuidv7(), d.unit_id, 'DEPOSIT', d.method, d.amount, d.id, d.appointment_id, d.received_at, d.received_by
FROM deposit d
UNION ALL
SELECT uuidv7(), c.unit_id, 'CREDIT_PAYOUT', c.method, c.amount, c.id, c.client_id, c.occurred_at, c.actor_id
FROM credit_entry c WHERE c.type = 'PAYOUT';

CREATE TRIGGER money_movement_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON money_movement
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

INSERT INTO permission (code, description, admin_only) VALUES
    ('cash:operate', 'Abrir, movimentar, fechar e consultar o caixa', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'cash:operate'),
    ('MANAGER', 'cash:operate'),
    ('RECEPTIONIST', 'cash:operate');
