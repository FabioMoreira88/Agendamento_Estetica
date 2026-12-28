ALTER TABLE appointment_history ADD COLUMN cancelled_by varchar(20)
    CHECK (cancelled_by IN ('CLIENT', 'ESTABLISHMENT'));
COMMENT ON COLUMN appointment_history.cancelled_by IS 'Quem desistiu. Nulo nos cancelamentos anteriores a este campo';

CREATE TABLE deposit_policy (
    unit_id      uuid    PRIMARY KEY REFERENCES unit (id),
    notice_hours integer NOT NULL CHECK (notice_hours BETWEEN 0 AND 720)
);

COMMENT ON TABLE deposit_policy IS 'Antecedência para o cliente cancelar sem perder o sinal. Unidades ausentes usam o padrão da aplicação';

CREATE TABLE deposit (
    id                 uuid           PRIMARY KEY,
    unit_id            uuid           NOT NULL REFERENCES unit (id),
    client_id          uuid           NOT NULL REFERENCES client (id),
    appointment_id     uuid           NOT NULL REFERENCES appointment (id),
    request_id         uuid           NOT NULL,
    method             varchar(20)    NOT NULL CHECK (method IN
        ('CASH', 'PIX', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'PAYMENT_LINK')),
    amount             numeric(12, 2) NOT NULL CHECK (amount > 0),
    installments       integer        NOT NULL CHECK (installments BETWEEN 1 AND 12),
    authorization_code varchar(40),
    notice_hours       integer        NOT NULL CHECK (notice_hours >= 0),
    received_at        timestamptz    NOT NULL,
    received_by        uuid           NOT NULL REFERENCES app_user (id),
    status             varchar(20)    NOT NULL CHECK (status IN ('HELD', 'APPLIED', 'CREDITED', 'KEPT')),
    settled_at         timestamptz,
    settled_by         uuid           REFERENCES app_user (id),
    settle_reason      varchar(300),
    CONSTRAINT deposit_request_key UNIQUE (request_id),
    CONSTRAINT deposit_installments CHECK (installments = 1 OR method = 'CREDIT_CARD'),
    CONSTRAINT deposit_settled CHECK ((status = 'HELD') = (settled_at IS NULL))
);

COMMENT ON TABLE deposit IS 'Sinal pago antes do atendimento';
COMMENT ON COLUMN deposit.notice_hours IS 'Regra que valia quando o cliente pagou';
CREATE INDEX deposit_appointment_idx ON deposit (appointment_id);
CREATE INDEX deposit_unit_idx ON deposit (unit_id, received_at);

-- Só a situação do sinal muda. O que foi recebido, não.
CREATE FUNCTION protect_deposit() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.unit_id, NEW.client_id, NEW.appointment_id, NEW.request_id, NEW.method, NEW.amount,
        NEW.installments, NEW.authorization_code, NEW.notice_hours, NEW.received_at, NEW.received_by)
        IS DISTINCT FROM
       (OLD.id, OLD.unit_id, OLD.client_id, OLD.appointment_id, OLD.request_id, OLD.method, OLD.amount,
        OLD.installments, OLD.authorization_code, OLD.notice_hours, OLD.received_at, OLD.received_by)
    THEN
        RAISE EXCEPTION 'deposit só aceita mudança de situação';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER deposit_received_values
    BEFORE UPDATE ON deposit
    FOR EACH ROW EXECUTE FUNCTION protect_deposit();

CREATE TRIGGER deposit_not_deletable
    BEFORE DELETE OR TRUNCATE ON deposit
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

ALTER TABLE payment DROP CONSTRAINT payment_method_check;
ALTER TABLE payment ADD CONSTRAINT payment_method_check CHECK (method IN
    ('CASH', 'PIX', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'PAYMENT_LINK', 'DEPOSIT', 'CLIENT_CREDIT'));

CREATE TABLE credit_entry (
    id          uuid           PRIMARY KEY,
    client_id   uuid           NOT NULL REFERENCES client (id),
    unit_id     uuid           NOT NULL REFERENCES unit (id),
    type        varchar(20)    NOT NULL,
    amount      numeric(12, 2) NOT NULL,
    deposit_id  uuid           REFERENCES deposit (id),
    payment_id  uuid           REFERENCES payment (id),
    request_id  uuid,
    method      varchar(20)    CHECK (method IN
        ('CASH', 'PIX', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'PAYMENT_LINK')),
    reason      varchar(300),
    occurred_at timestamptz    NOT NULL,
    actor_id    uuid           NOT NULL REFERENCES app_user (id),
    CONSTRAINT credit_entry_request_key UNIQUE (request_id),
    CONSTRAINT credit_entry_type CHECK (
        CASE type
            WHEN 'DEPOSIT' THEN amount > 0 AND deposit_id IS NOT NULL
            WHEN 'SALE_REFUND' THEN amount > 0 AND payment_id IS NOT NULL
            WHEN 'SALE_PAYMENT' THEN amount < 0 AND payment_id IS NOT NULL
            WHEN 'PAYOUT' THEN amount < 0 AND method IS NOT NULL AND request_id IS NOT NULL
            ELSE false
        END
    )
);

COMMENT ON TABLE credit_entry IS 'Extrato do crédito do cliente. O saldo é a soma, vale em todas as unidades e nunca fica negativo';
COMMENT ON COLUMN credit_entry.method IS 'Como o crédito foi devolvido ao cliente';
CREATE INDEX credit_entry_client_idx ON credit_entry (client_id, occurred_at);

CREATE TRIGGER credit_entry_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON credit_entry
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

UPDATE permission SET description = 'Registrar pagamentos e sinais' WHERE code = 'payment:register';
UPDATE permission SET description = 'Estornar pagamentos e devolver sinais e créditos' WHERE code = 'payment:refund';

INSERT INTO permission (code, description, admin_only) VALUES
    ('deposit-policy:manage', 'Definir a regra de cancelamento do sinal', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'deposit-policy:manage'),
    ('MANAGER', 'deposit-policy:manage');
