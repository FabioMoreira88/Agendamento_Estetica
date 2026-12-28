CREATE TABLE service_category (
    id         uuid        PRIMARY KEY,
    name       citext      NOT NULL CONSTRAINT service_category_name_length CHECK (length(name) BETWEEN 1 AND 80),
    active     boolean     NOT NULL,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT service_category_name_key UNIQUE (name)
);

CREATE TABLE resource_type (
    id         uuid        PRIMARY KEY,
    name       citext      NOT NULL CONSTRAINT resource_type_name_length CHECK (length(name) BETWEEN 1 AND 80),
    active     boolean     NOT NULL,
    version    bigint      NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT resource_type_name_key UNIQUE (name)
);

COMMENT ON TABLE resource_type IS 'Tipo de sala ou equipamento, como Sala de massagem ou Aparelho de laser';

CREATE TABLE service (
    id               uuid          PRIMARY KEY,
    category_id      uuid          NOT NULL REFERENCES service_category (id),
    name             citext        NOT NULL CONSTRAINT service_name_length CHECK (length(name) BETWEEN 1 AND 120),
    description      varchar(2000),
    duration_minutes integer       NOT NULL CHECK (duration_minutes BETWEEN 5 AND 720),
    buffer_minutes   integer       NOT NULL CHECK (buffer_minutes BETWEEN 0 AND 240),
    price            numeric(12, 2) NOT NULL CHECK (price >= 0),
    estimated_cost   numeric(12, 2) CHECK (estimated_cost >= 0),
    commission_type  varchar(10)   CHECK (commission_type IN ('PERCENT', 'FIXED')),
    commission_value numeric(12, 2) CHECK (commission_value > 0),
    active           boolean       NOT NULL,
    version          bigint        NOT NULL,
    created_at       timestamptz   NOT NULL,
    updated_at       timestamptz   NOT NULL,
    CONSTRAINT service_name_key UNIQUE (name),
    CONSTRAINT service_commission CHECK (
        (commission_type IS NULL) = (commission_value IS NULL)
        AND (commission_type IS DISTINCT FROM 'PERCENT' OR commission_value <= 100)
    )
);

COMMENT ON COLUMN service.buffer_minutes IS 'Intervalo depois do atendimento, que ocupa o profissional e a sala';
CREATE INDEX service_category_idx ON service (category_id);

CREATE TABLE service_resource_type (
    service_id       uuid NOT NULL REFERENCES service (id),
    resource_type_id uuid NOT NULL REFERENCES resource_type (id),
    PRIMARY KEY (service_id, resource_type_id)
);

COMMENT ON TABLE service_resource_type IS 'O serviço ocupa um recurso livre de cada tipo listado';
CREATE INDEX service_resource_type_type_idx ON service_resource_type (resource_type_id);

CREATE TABLE resource (
    id               uuid        PRIMARY KEY,
    unit_id          uuid        NOT NULL REFERENCES unit (id),
    resource_type_id uuid        NOT NULL REFERENCES resource_type (id),
    name             citext      NOT NULL CONSTRAINT resource_name_length CHECK (length(name) BETWEEN 1 AND 80),
    active           boolean     NOT NULL,
    version          bigint      NOT NULL,
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL,
    CONSTRAINT resource_name_key UNIQUE (unit_id, name)
);

CREATE INDEX resource_type_idx ON resource (resource_type_id, unit_id);

INSERT INTO permission (code, description, admin_only) VALUES
    ('catalog:read', 'Ver serviços, salas e equipamentos', false),
    ('catalog:manage', 'Editar serviços, preços e comissões', false),
    ('resource:manage', 'Editar salas e equipamentos', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'catalog:read'),
    ('ADMIN', 'catalog:manage'),
    ('ADMIN', 'resource:manage'),
    ('MANAGER', 'catalog:read'),
    ('RECEPTIONIST', 'catalog:read'),
    ('PROFESSIONAL', 'catalog:read');
