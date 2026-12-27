CREATE TABLE app_user (
    id            uuid         PRIMARY KEY,
    name          varchar(120) NOT NULL,
    email         citext       NOT NULL CONSTRAINT app_user_email_length CHECK (length(email) <= 254),
    phone         varchar(20),
    password_hash varchar(255),
    active        boolean      NOT NULL,
    version       bigint       NOT NULL,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    CONSTRAINT app_user_email_key UNIQUE (email)
);

COMMENT ON COLUMN app_user.password_hash IS 'Nulo até a pessoa definir a senha pelo convite';

CREATE TABLE permission (
    code        varchar(60)  PRIMARY KEY,
    description varchar(200) NOT NULL
);

CREATE TABLE role (
    code     varchar(30) PRIMARY KEY,
    name     varchar(60) NOT NULL,
    editable boolean     NOT NULL
);

CREATE TABLE role_permission (
    role_code       varchar(30) NOT NULL REFERENCES role (code),
    permission_code varchar(60) NOT NULL REFERENCES permission (code),
    PRIMARY KEY (role_code, permission_code)
);

CREATE TABLE role_assignment (
    id        uuid        PRIMARY KEY,
    user_id   uuid        NOT NULL REFERENCES app_user (id),
    role_code varchar(30) NOT NULL REFERENCES role (code),
    unit_id   uuid        REFERENCES unit (id),
    CONSTRAINT role_assignment_key UNIQUE NULLS NOT DISTINCT (user_id, role_code, unit_id)
);

COMMENT ON COLUMN role_assignment.unit_id IS 'Nulo significa todas as unidades';
CREATE INDEX role_assignment_unit_idx ON role_assignment (unit_id);

CREATE TABLE user_session (
    id                     uuid         PRIMARY KEY,
    user_id                uuid         NOT NULL REFERENCES app_user (id),
    client                 varchar(10)  NOT NULL CHECK (client IN ('WEB', 'MOBILE')),
    user_agent             varchar(255),
    refresh_token_hash     varchar(64)  NOT NULL,
    previous_token_hash    varchar(64),
    created_at             timestamptz  NOT NULL,
    refreshed_at           timestamptz  NOT NULL,
    expires_at             timestamptz  NOT NULL,
    revoked_at             timestamptz
);

CREATE INDEX user_session_active_idx ON user_session (user_id) WHERE revoked_at IS NULL;

CREATE TABLE user_token (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES app_user (id),
    token_hash varchar(64) NOT NULL CONSTRAINT user_token_hash_key UNIQUE,
    created_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz
);

COMMENT ON TABLE user_token IS 'Links de uso único para definir a senha';
CREATE INDEX user_token_open_idx ON user_token (user_id) WHERE used_at IS NULL;

ALTER TABLE audit_log ADD CONSTRAINT audit_log_actor_fkey FOREIGN KEY (actor_id) REFERENCES app_user (id);

INSERT INTO permission (code, description) VALUES
    ('user:read', 'Ver usuários'),
    ('user:manage', 'Criar, editar e desativar usuários'),
    ('role:manage', 'Alterar as permissões dos perfis'),
    ('unit:manage', 'Gerenciar unidades'),
    ('audit:read', 'Consultar a auditoria');

INSERT INTO role (code, name, editable) VALUES
    ('ADMIN', 'Administrador', false),
    ('MANAGER', 'Gerente', true),
    ('RECEPTIONIST', 'Recepcionista', true),
    ('PROFESSIONAL', 'Profissional', true),
    ('CLIENT', 'Cliente', false);

INSERT INTO role_permission (role_code, permission_code)
SELECT 'ADMIN', code FROM permission
UNION ALL
SELECT 'MANAGER', code FROM permission WHERE code IN ('user:read', 'user:manage', 'audit:read');
