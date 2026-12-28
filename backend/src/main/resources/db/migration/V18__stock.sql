CREATE TABLE product_category (
    id         uuid        PRIMARY KEY,
    name       citext      NOT NULL CHECK (length(name) <= 80),
    active     boolean     NOT NULL,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT product_category_name_key UNIQUE (name)
);

CREATE TABLE product (
    id          uuid        PRIMARY KEY,
    name        citext      NOT NULL CHECK (length(name) <= 120),
    category_id uuid        NOT NULL REFERENCES product_category (id),
    measure     varchar(20) NOT NULL CHECK (measure IN ('UNIT', 'MILLILITER', 'GRAM')),
    tracks_lots boolean     NOT NULL,
    active      boolean     NOT NULL,
    version     bigint      NOT NULL,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    CONSTRAINT product_name_key UNIQUE (name)
);

COMMENT ON COLUMN product.tracks_lots IS 'Se cada entrada precisa informar a validade';
CREATE INDEX product_category_idx ON product (category_id);

CREATE TABLE service_product (
    id         uuid           PRIMARY KEY,
    service_id uuid           NOT NULL REFERENCES service (id),
    product_id uuid           NOT NULL REFERENCES product (id),
    quantity   numeric(12, 3) NOT NULL CHECK (quantity > 0),
    CONSTRAINT service_product_key UNIQUE (service_id, product_id)
);

COMMENT ON TABLE service_product IS 'O que cada serviço consome quando o atendimento é concluído';
CREATE INDEX service_product_product_idx ON service_product (product_id);

CREATE TABLE stock_balance (
    id           uuid           PRIMARY KEY,
    unit_id      uuid           NOT NULL REFERENCES unit (id),
    product_id   uuid           NOT NULL REFERENCES product (id),
    quantity     numeric(12, 3) NOT NULL DEFAULT 0,
    average_cost numeric(14, 4) NOT NULL DEFAULT 0 CHECK (average_cost >= 0),
    minimum      numeric(12, 3) NOT NULL DEFAULT 0 CHECK (minimum >= 0),
    movements    integer        NOT NULL DEFAULT 0 CHECK (movements >= 0),
    CONSTRAINT stock_balance_key UNIQUE (unit_id, product_id)
);

COMMENT ON TABLE stock_balance IS 'Resultado das movimentações de um produto em uma unidade. É a linha travada a cada movimentação';
COMMENT ON COLUMN stock_balance.quantity IS 'Fica negativo quando um atendimento usa mais do que havia registrado';
COMMENT ON COLUMN stock_balance.movements IS 'Número da última movimentação';
CREATE INDEX stock_balance_product_idx ON stock_balance (product_id);

CREATE TABLE stock_lot (
    id         uuid           PRIMARY KEY,
    balance_id uuid           NOT NULL REFERENCES stock_balance (id),
    code       varchar(60),
    expires_on date           NOT NULL,
    quantity   numeric(12, 3) NOT NULL CHECK (quantity >= 0),
    CONSTRAINT stock_lot_key UNIQUE NULLS NOT DISTINCT (balance_id, code, expires_on)
);

COMMENT ON TABLE stock_lot IS 'Parte do saldo que tem validade';

CREATE TABLE stock_operation (
    id             uuid        PRIMARY KEY,
    kind           varchar(20) NOT NULL
        CHECK (kind IN ('ENTRY', 'CONSUMPTION', 'INTERNAL_USE', 'LOSS', 'RETURN', 'COUNT', 'REVERSAL')),
    unit_id        uuid        NOT NULL REFERENCES unit (id),
    request_id     uuid,
    happened_on    date        NOT NULL,
    supplier_id    uuid        REFERENCES supplier (id),
    document       varchar(60),
    reason         varchar(300),
    appointment_id uuid        REFERENCES appointment (id),
    reversed_id    uuid        REFERENCES stock_operation (id),
    created_by     uuid        NOT NULL REFERENCES app_user (id),
    created_at     timestamptz NOT NULL,
    CONSTRAINT stock_operation_request_key UNIQUE (request_id),
    CONSTRAINT stock_operation_appointment_key UNIQUE (appointment_id),
    CONSTRAINT stock_operation_reversed_key UNIQUE (reversed_id),
    CONSTRAINT stock_operation_origin CHECK (
        (kind = 'CONSUMPTION') = (appointment_id IS NOT NULL) AND (kind = 'REVERSAL') = (reversed_id IS NOT NULL))
);

COMMENT ON TABLE stock_operation IS 'Entrada, saída, contagem ou consumo, com um ou mais produtos';
COMMENT ON COLUMN stock_operation.happened_on IS 'Dia do registro na unidade';
CREATE INDEX stock_operation_unit_idx ON stock_operation (unit_id, happened_on);

CREATE TABLE stock_movement (
    id            uuid           PRIMARY KEY,
    operation_id  uuid           NOT NULL REFERENCES stock_operation (id),
    balance_id    uuid           NOT NULL REFERENCES stock_balance (id),
    number        integer        NOT NULL CHECK (number > 0),
    lot_id        uuid           REFERENCES stock_lot (id),
    service_id    uuid           REFERENCES service (id),
    quantity      numeric(12, 3) NOT NULL,
    lot_quantity  numeric(12, 3) NOT NULL,
    cost          numeric(12, 2) NOT NULL CHECK (cost >= 0),
    balance_after numeric(12, 3) NOT NULL,
    average_after numeric(14, 4) NOT NULL CHECK (average_after >= 0),
    CONSTRAINT stock_movement_number_key UNIQUE (balance_id, number),
    CONSTRAINT stock_movement_lot CHECK (lot_id IS NOT NULL OR lot_quantity = 0)
);

COMMENT ON COLUMN stock_movement.quantity IS 'Positiva quando entra e negativa quando sai';
COMMENT ON COLUMN stock_movement.lot_quantity IS 'Mudança no lote. É menor que a entrada quando parte dela cobre um saldo negativo';
COMMENT ON COLUMN stock_movement.cost IS 'Valor da quantidade movimentada, sem sinal. Nas saídas usa o custo médio';
CREATE INDEX stock_movement_operation_idx ON stock_movement (operation_id);
CREATE INDEX stock_movement_lot_idx ON stock_movement (lot_id);

CREATE TRIGGER stock_operation_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON stock_operation
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

CREATE TRIGGER stock_movement_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON stock_movement
    FOR EACH STATEMENT EXECUTE FUNCTION reject_financial_change();

INSERT INTO permission (code, description, admin_only) VALUES
    ('stock:manage', 'Controlar o estoque', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'stock:manage'),
    ('MANAGER', 'stock:manage');
