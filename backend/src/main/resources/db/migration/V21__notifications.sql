CREATE TABLE notification_setting (
    unit_id        uuid        PRIMARY KEY REFERENCES unit (id),
    email_enabled  boolean     NOT NULL,
    reminder_hours integer     NOT NULL CHECK (reminder_hours BETWEEN 1 AND 168),
    package_days   integer     NOT NULL CHECK (package_days BETWEEN 1 AND 90)
);

COMMENT ON TABLE notification_setting IS 'Sem linha, a unidade usa os valores iniciais, com o envio por e-mail desligado';

CREATE TABLE notification_setting_disabled_type (
    unit_id uuid        NOT NULL REFERENCES notification_setting (unit_id),
    type    varchar(30) NOT NULL,
    PRIMARY KEY (unit_id, type)
);

CREATE TABLE notification (
    id          uuid         PRIMARY KEY,
    unit_id     uuid         NOT NULL REFERENCES unit (id),
    client_id   uuid         NOT NULL REFERENCES client (id),
    type        varchar(30)  NOT NULL,
    subject_id  uuid         NOT NULL,
    -- O mesmo acontecimento nunca gera dois avisos.
    unique_key  varchar(150) NOT NULL CONSTRAINT notification_unique_key UNIQUE,
    title       varchar(100) NOT NULL,
    body        varchar(500) NOT NULL,
    valid_until timestamptz,
    created_at  timestamptz  NOT NULL
);

COMMENT ON COLUMN notification.subject_id IS 'O agendamento, a conta ou o pacote de que o aviso trata';
COMMENT ON COLUMN notification.valid_until IS 'Depois deste momento o aviso não faz mais sentido e não é enviado';
CREATE INDEX notification_unit_idx ON notification (unit_id, created_at);
CREATE INDEX notification_client_idx ON notification (client_id, created_at);
CREATE INDEX notification_subject_idx ON notification (subject_id);

CREATE TABLE notification_delivery (
    id              uuid        PRIMARY KEY,
    notification_id uuid        NOT NULL REFERENCES notification (id),
    channel         varchar(20) NOT NULL,
    status          varchar(20) NOT NULL,
    skip_reason     varchar(30),
    tries           integer     NOT NULL,
    next_try_at     timestamptz,
    claimed_at      timestamptz,
    finished_at     timestamptz,
    CONSTRAINT notification_delivery_channel_key UNIQUE (notification_id, channel),
    CHECK ((status = 'PENDING') = (next_try_at IS NOT NULL)),
    CHECK ((status = 'SENDING') = (claimed_at IS NOT NULL)),
    CHECK ((status = 'SKIPPED') = (skip_reason IS NOT NULL)),
    CHECK ((status IN ('SENT', 'FAILED', 'SKIPPED')) = (finished_at IS NOT NULL))
);

CREATE INDEX notification_delivery_open_idx ON notification_delivery (status, next_try_at)
    WHERE status IN ('PENDING', 'SENDING');

CREATE TABLE notification_attempt (
    id           uuid        PRIMARY KEY,
    delivery_id  uuid        NOT NULL REFERENCES notification_delivery (id),
    attempted_at timestamptz NOT NULL,
    result       varchar(30) NOT NULL
);

COMMENT ON TABLE notification_attempt IS 'Não guarda o endereço nem a resposta do servidor, que pode citá-lo';
CREATE INDEX notification_attempt_delivery_idx ON notification_attempt (delivery_id);

INSERT INTO permission (code, description, admin_only) VALUES
    ('notification:read', 'Ver os avisos enviados aos clientes', false),
    ('notification:manage', 'Configurar e reenviar os avisos aos clientes', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'notification:read'),
    ('ADMIN', 'notification:manage'),
    ('MANAGER', 'notification:read'),
    ('MANAGER', 'notification:manage'),
    ('RECEPTIONIST', 'notification:read');
