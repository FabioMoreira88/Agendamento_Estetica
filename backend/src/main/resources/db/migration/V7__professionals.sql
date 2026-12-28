-- Permite recusar no banco períodos sobrepostos da mesma pessoa.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE professional (
    id          uuid         PRIMARY KEY,
    name        varchar(120) NOT NULL,
    phone       varchar(20),
    email       varchar(254),
    specialties varchar(300),
    user_id     uuid         REFERENCES app_user (id),
    active      boolean      NOT NULL,
    version     bigint       NOT NULL,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    CONSTRAINT professional_user_key UNIQUE (user_id)
);

COMMENT ON COLUMN professional.user_id IS 'Usuário com que a pessoa entra no sistema, quando ela tem acesso';

CREATE TABLE professional_unit (
    professional_id uuid NOT NULL REFERENCES professional (id),
    unit_id         uuid NOT NULL REFERENCES unit (id),
    PRIMARY KEY (professional_id, unit_id)
);

CREATE INDEX professional_unit_unit_idx ON professional_unit (unit_id);

CREATE TABLE professional_service (
    professional_id uuid NOT NULL REFERENCES professional (id),
    service_id      uuid NOT NULL REFERENCES service (id),
    PRIMARY KEY (professional_id, service_id)
);

CREATE INDEX professional_service_service_idx ON professional_service (service_id);

CREATE TABLE work_schedule (
    professional_id uuid       NOT NULL REFERENCES professional (id),
    unit_id         uuid       NOT NULL REFERENCES unit (id),
    day_of_week     varchar(9) NOT NULL CHECK (day_of_week IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    starts_at       time       NOT NULL,
    ends_at         time       NOT NULL,
    PRIMARY KEY (professional_id, day_of_week, starts_at),
    CONSTRAINT work_schedule_order CHECK (starts_at < ends_at),
    CONSTRAINT work_schedule_no_overlap EXCLUDE USING gist (
        professional_id WITH =,
        day_of_week WITH =,
        tsrange(date '2000-01-01' + starts_at, date '2000-01-01' + ends_at) WITH &&
    )
);

COMMENT ON TABLE work_schedule IS 'Períodos de trabalho que se repetem toda semana, no horário local da unidade';

CREATE TABLE schedule_block (
    id              uuid         PRIMARY KEY,
    unit_id         uuid         NOT NULL REFERENCES unit (id),
    professional_id uuid         REFERENCES professional (id),
    starts_at       timestamptz  NOT NULL,
    ends_at         timestamptz  NOT NULL,
    reason          varchar(200),
    version         bigint       NOT NULL,
    created_at      timestamptz  NOT NULL,
    updated_at      timestamptz  NOT NULL,
    CONSTRAINT schedule_block_order CHECK (starts_at < ends_at)
);

COMMENT ON COLUMN schedule_block.professional_id IS 'Nulo quando o bloqueio vale para a unidade inteira, como em um feriado';
CREATE INDEX schedule_block_unit_idx ON schedule_block (unit_id, ends_at);
CREATE INDEX schedule_block_professional_idx ON schedule_block (professional_id, ends_at);

INSERT INTO permission (code, description, admin_only) VALUES
    ('professional:read', 'Ver profissionais, horários e bloqueios', false),
    ('professional:manage', 'Editar profissionais e horários de trabalho', false),
    ('schedule-block:manage', 'Bloquear horários da agenda', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'professional:read'),
    ('ADMIN', 'professional:manage'),
    ('ADMIN', 'schedule-block:manage'),
    ('MANAGER', 'professional:read'),
    ('MANAGER', 'professional:manage'),
    ('MANAGER', 'schedule-block:manage'),
    ('RECEPTIONIST', 'professional:read'),
    ('RECEPTIONIST', 'schedule-block:manage');
