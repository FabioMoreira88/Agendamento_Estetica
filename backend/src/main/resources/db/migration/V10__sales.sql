CREATE TABLE sale (
    id              uuid           PRIMARY KEY,
    unit_id         uuid           NOT NULL REFERENCES unit (id),
    client_id       uuid           NOT NULL REFERENCES client (id),
    appointment_id  uuid           NOT NULL REFERENCES appointment (id),
    total           numeric(12, 2) NOT NULL,
    paid            numeric(12, 2) NOT NULL,
    discount_reason varchar(300),
    version         bigint         NOT NULL,
    created_at      timestamptz    NOT NULL,
    updated_at      timestamptz    NOT NULL,
    CONSTRAINT sale_appointment_key UNIQUE (appointment_id),
    CONSTRAINT sale_paid_within_total CHECK (paid >= 0 AND paid <= total)
);

COMMENT ON TABLE sale IS 'Conta de um atendimento, aberta na chegada do cliente';
COMMENT ON COLUMN sale.total IS 'Soma dos serviços, já com os descontos';
COMMENT ON COLUMN sale.paid IS 'Soma dos pagamentos, já sem o que foi estornado';
CREATE INDEX sale_unit_idx ON sale (unit_id, created_at);
CREATE INDEX sale_client_idx ON sale (client_id, created_at);
CREATE INDEX sale_due_idx ON sale (unit_id, created_at) WHERE paid < total;

CREATE TABLE sale_item (
    id              uuid           PRIMARY KEY,
    sale_id         uuid           NOT NULL REFERENCES sale (id),
    position        integer        NOT NULL,
    service_id      uuid           NOT NULL REFERENCES service (id),
    professional_id uuid           NOT NULL REFERENCES professional (id),
    description     varchar(120)   NOT NULL,
    price           numeric(12, 2) NOT NULL,
    discount        numeric(12, 2) NOT NULL,
    CONSTRAINT sale_item_discount CHECK (discount >= 0 AND discount <= price)
);

COMMENT ON COLUMN sale_item.description IS 'Nome do serviço quando a conta foi aberta';
CREATE INDEX sale_item_sale_idx ON sale_item (sale_id);

CREATE TABLE payment (
    id                 uuid           PRIMARY KEY,
    sale_id            uuid           NOT NULL REFERENCES sale (id),
    request_id         uuid           NOT NULL,
    method             varchar(20)    NOT NULL CHECK (method IN
        ('CASH', 'PIX', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'PAYMENT_LINK')),
    amount             numeric(12, 2) NOT NULL CHECK (amount > 0),
    installments       integer        NOT NULL CHECK (installments BETWEEN 1 AND 12),
    authorization_code varchar(40),
    received_at        timestamptz    NOT NULL,
    received_by        uuid           NOT NULL REFERENCES app_user (id),
    CONSTRAINT payment_request_key UNIQUE (request_id),
    CONSTRAINT payment_installments CHECK (installments = 1 OR method = 'CREDIT_CARD')
);

COMMENT ON COLUMN payment.request_id IS 'Gerado por quem envia, para que uma repetição não registre em dobro';
COMMENT ON COLUMN payment.authorization_code IS 'Código do comprovante da maquininha ou do banco. Nunca o número do cartão';
CREATE INDEX payment_sale_idx ON payment (sale_id);

CREATE TABLE refund (
    id          uuid           PRIMARY KEY,
    payment_id  uuid           NOT NULL REFERENCES payment (id),
    request_id  uuid           NOT NULL,
    amount      numeric(12, 2) NOT NULL CHECK (amount > 0),
    reason      varchar(300)   NOT NULL,
    refunded_at timestamptz    NOT NULL,
    refunded_by uuid           NOT NULL REFERENCES app_user (id),
    CONSTRAINT refund_request_key UNIQUE (request_id)
);

CREATE INDEX refund_payment_idx ON refund (payment_id);

-- O histórico financeiro não se altera. Um erro se corrige com um estorno.
CREATE FUNCTION reject_financial_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% não aceita alterações nem exclusões', TG_TABLE_NAME;
END;
$$;

CREATE TRIGGER payment_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON payment
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TRIGGER refund_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON refund
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TRIGGER sale_not_deletable
    BEFORE DELETE OR TRUNCATE ON sale
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

-- Atendimentos que começaram antes de existirem as contas.
INSERT INTO sale (id, unit_id, client_id, appointment_id, total, paid, version, created_at, updated_at)
SELECT uuidv7(), a.unit_id, a.client_id, a.id,
       (SELECT sum(i.price) FROM appointment_item i WHERE i.appointment_id = a.id),
       0, 0, arrival.occurred_at, arrival.occurred_at
FROM appointment a
CROSS JOIN LATERAL (
    SELECT coalesce(min(h.occurred_at), a.updated_at) AS occurred_at
    FROM appointment_history h
    WHERE h.appointment_id = a.id AND h.status = 'IN_PROGRESS'
) arrival
WHERE a.status IN ('IN_PROGRESS', 'COMPLETED');

INSERT INTO sale_item (id, sale_id, position, service_id, professional_id, description, price, discount)
SELECT uuidv7(), sale.id, i.position, i.service_id, i.professional_id, service.name, i.price, 0
FROM sale
JOIN appointment_item i ON i.appointment_id = sale.appointment_id
JOIN service ON service.id = i.service_id;

INSERT INTO permission (code, description, admin_only) VALUES
    ('sale:read', 'Ver as contas e os pagamentos dos clientes', false),
    ('sale:discount', 'Dar desconto nas contas', false),
    ('payment:register', 'Registrar pagamentos', false),
    ('payment:refund', 'Estornar pagamentos', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'sale:read'),
    ('ADMIN', 'sale:discount'),
    ('ADMIN', 'payment:register'),
    ('ADMIN', 'payment:refund'),
    ('MANAGER', 'sale:read'),
    ('MANAGER', 'sale:discount'),
    ('MANAGER', 'payment:register'),
    ('MANAGER', 'payment:refund'),
    ('RECEPTIONIST', 'sale:read'),
    ('RECEPTIONIST', 'payment:register');
