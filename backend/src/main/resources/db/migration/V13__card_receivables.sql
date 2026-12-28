CREATE TABLE card_terms (
    unit_id     uuid    PRIMARY KEY REFERENCES unit (id),
    anticipated boolean NOT NULL
);

COMMENT ON TABLE card_terms IS 'Contrato da unidade com a operadora da maquininha';
COMMENT ON COLUMN card_terms.anticipated IS 'Se as vendas parceladas caem de uma vez, e não uma parcela por mês';

CREATE TABLE card_rate (
    unit_id      uuid          NOT NULL REFERENCES card_terms (unit_id),
    method       varchar(20)   NOT NULL CHECK (method IN ('DEBIT_CARD', 'CREDIT_CARD', 'PAYMENT_LINK')),
    installments integer       NOT NULL CHECK (installments BETWEEN 1 AND 12),
    percent      numeric(5, 2) NOT NULL CHECK (percent BETWEEN 0 AND 50),
    days         integer       NOT NULL CHECK (days BETWEEN 0 AND 60),
    PRIMARY KEY (unit_id, method, installments),
    CONSTRAINT card_rate_installments CHECK (installments = 1 OR method = 'CREDIT_CARD')
);

COMMENT ON COLUMN card_rate.days IS 'Dias da venda até cair a primeira parcela';

CREATE TABLE card_settlement (
    id                uuid           PRIMARY KEY,
    unit_id           uuid           NOT NULL REFERENCES unit (id),
    received_on       date           NOT NULL,
    items             integer        NOT NULL CHECK (items > 0),
    expected_amount   numeric(12, 2) NOT NULL CHECK (expected_amount >= 0),
    received_amount   numeric(12, 2) NOT NULL CHECK (received_amount >= 0),
    difference_reason varchar(300),
    settled_at        timestamptz    NOT NULL,
    settled_by        uuid           NOT NULL REFERENCES app_user (id),
    reversed_at       timestamptz,
    reversed_by       uuid           REFERENCES app_user (id),
    reversal_reason   varchar(300),
    CONSTRAINT card_settlement_difference CHECK (
        (expected_amount = received_amount) = (difference_reason IS NULL)),
    CONSTRAINT card_settlement_reversal CHECK (
        num_nulls(reversed_at, reversed_by, reversal_reason) IN (0, 3))
);

COMMENT ON TABLE card_settlement IS 'Depósito da operadora conferido com o extrato. Desfazer guarda o registro e solta as parcelas';
CREATE INDEX card_settlement_unit_idx ON card_settlement (unit_id, received_on);

CREATE FUNCTION protect_card_settlement() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.reversed_at IS NOT NULL
        OR (NEW.id, NEW.unit_id, NEW.received_on, NEW.items, NEW.expected_amount, NEW.received_amount,
            NEW.difference_reason, NEW.settled_at, NEW.settled_by)
            IS DISTINCT FROM
           (OLD.id, OLD.unit_id, OLD.received_on, OLD.items, OLD.expected_amount, OLD.received_amount,
            OLD.difference_reason, OLD.settled_at, OLD.settled_by)
    THEN
        RAISE EXCEPTION 'card_settlement só aceita ser desfeito, uma vez';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER card_settlement_recorded_values
    BEFORE UPDATE ON card_settlement
    FOR EACH ROW EXECUTE FUNCTION protect_card_settlement();

CREATE TRIGGER card_settlement_not_deletable
    BEFORE DELETE OR TRUNCATE ON card_settlement
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TABLE card_receivable (
    id                 uuid           PRIMARY KEY,
    unit_id            uuid           NOT NULL REFERENCES unit (id),
    type               varchar(20)    NOT NULL CHECK (type IN
        ('SALE_PAYMENT', 'DEPOSIT', 'SALE_REFUND', 'CREDIT_PAYOUT')),
    source_id          uuid           NOT NULL,
    subject_id         uuid           NOT NULL,
    method             varchar(20)    NOT NULL CHECK (method IN ('DEBIT_CARD', 'CREDIT_CARD', 'PAYMENT_LINK')),
    installment        integer        NOT NULL,
    installments       integer        NOT NULL,
    authorization_code varchar(40),
    sold_at            timestamptz    NOT NULL,
    gross              numeric(12, 2) NOT NULL,
    refunded           numeric(12, 2) NOT NULL,
    fee_percent        numeric(5, 2),
    fee                numeric(12, 2) NOT NULL,
    due_on             date           NOT NULL,
    settlement_id      uuid           REFERENCES card_settlement (id),
    CONSTRAINT card_receivable_source_key UNIQUE (type, source_id, installment),
    CONSTRAINT card_receivable_installment CHECK (installment BETWEEN 1 AND installments),
    CONSTRAINT card_receivable_refunded CHECK (
        CASE WHEN gross > 0 THEN refunded BETWEEN 0 AND gross ELSE refunded = 0 END),
    CONSTRAINT card_receivable_direction CHECK (
        CASE WHEN type IN ('SALE_PAYMENT', 'DEPOSIT') THEN gross > 0 AND fee >= 0 ELSE gross < 0 AND fee <= 0 END),
    CONSTRAINT card_receivable_fee CHECK (fee_percent IS NOT NULL OR fee = 0)
);

COMMENT ON TABLE card_receivable IS 'Parcela que a operadora deve depositar, ou descontar quando o valor é negativo';
COMMENT ON COLUMN card_receivable.refunded IS 'Parte estornada antes de a parcela cair';
COMMENT ON COLUMN card_receivable.fee_percent IS 'Taxa que valia no dia da venda. Nula quando não estava cadastrada';
COMMENT ON COLUMN card_receivable.due_on IS 'Previsão, no fuso da unidade, sem contar feriados';
CREATE INDEX card_receivable_unit_idx ON card_receivable (unit_id, due_on);
CREATE INDEX card_receivable_settlement_idx ON card_receivable (settlement_id);

-- A venda não muda, e a parcela conferida só muda se a conferência for desfeita.
CREATE FUNCTION protect_card_receivable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.unit_id, NEW.type, NEW.source_id, NEW.subject_id, NEW.method, NEW.installment, NEW.installments,
        NEW.authorization_code, NEW.sold_at, NEW.gross, NEW.fee_percent, NEW.due_on)
        IS DISTINCT FROM
       (OLD.id, OLD.unit_id, OLD.type, OLD.source_id, OLD.subject_id, OLD.method, OLD.installment, OLD.installments,
        OLD.authorization_code, OLD.sold_at, OLD.gross, OLD.fee_percent, OLD.due_on)
        OR (OLD.settlement_id IS NOT NULL
            AND ((NEW.refunded, NEW.fee) IS DISTINCT FROM (OLD.refunded, OLD.fee) OR NEW.settlement_id IS NOT NULL))
    THEN
        RAISE EXCEPTION 'card_receivable não aceita mudar o que já foi registrado';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER card_receivable_recorded_values
    BEFORE UPDATE ON card_receivable
    FOR EACH ROW EXECUTE FUNCTION protect_card_receivable();

CREATE TRIGGER card_receivable_not_deletable
    BEFORE DELETE OR TRUNCATE ON card_receivable
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

-- Vendas anteriores, já sem o que foi estornado. A taxa delas não é conhecida.
INSERT INTO card_receivable (id, unit_id, type, source_id, subject_id, method, installment, installments,
                             authorization_code, sold_at, gross, refunded, fee, due_on)
SELECT uuidv7(), sold.unit_id, sold.type, sold.id, sold.subject_id, sold.method, n, sold.installments,
       sold.authorization_code, sold.sold_at,
       trunc(sold.amount / sold.installments, 2)
           + CASE WHEN n = 1 THEN sold.amount - trunc(sold.amount / sold.installments, 2) * sold.installments ELSE 0 END,
       0, 0,
       (sold.sold_at AT TIME ZONE unit.time_zone)::date
           + CASE sold.method WHEN 'DEBIT_CARD' THEN 1 ELSE 30 * n END
FROM (
    SELECT s.unit_id, 'SALE_PAYMENT' AS type, p.id, s.id AS subject_id, p.method, p.installments, p.authorization_code,
           p.received_at AS sold_at,
           p.amount - (SELECT coalesce(sum(r.amount), 0) FROM refund r WHERE r.payment_id = p.id) AS amount
    FROM payment p JOIN sale s ON s.id = p.sale_id
    UNION ALL
    SELECT d.unit_id, 'DEPOSIT', d.id, d.appointment_id, d.method, d.installments, d.authorization_code,
           d.received_at, d.amount
    FROM deposit d
) sold
JOIN unit ON unit.id = sold.unit_id
CROSS JOIN LATERAL generate_series(1, sold.installments) n
WHERE sold.method IN ('DEBIT_CARD', 'CREDIT_CARD', 'PAYMENT_LINK')
  AND trunc(sold.amount / sold.installments, 2) > 0;

INSERT INTO permission (code, description, admin_only) VALUES
    ('card:manage', 'Definir as taxas do cartão e conferir os recebimentos', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'card:manage'),
    ('MANAGER', 'card:manage');
