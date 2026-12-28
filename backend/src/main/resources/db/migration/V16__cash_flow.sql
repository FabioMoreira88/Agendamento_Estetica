CREATE TABLE opening_balance (
    unit_id uuid           PRIMARY KEY REFERENCES unit (id),
    amount  numeric(12, 2) NOT NULL,
    as_of   date           NOT NULL
);

COMMENT ON TABLE opening_balance IS 'Quanto a unidade tinha, somando contas e dinheiro, no começo de um dia';

INSERT INTO permission (code, description, admin_only) VALUES
    ('cash-flow:manage', 'Ver o fluxo de caixa e os indicadores e informar o saldo inicial', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'cash-flow:manage'),
    ('MANAGER', 'cash-flow:manage');
