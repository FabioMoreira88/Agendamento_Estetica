CREATE TABLE appointment (
    id         uuid          PRIMARY KEY,
    unit_id    uuid          NOT NULL REFERENCES unit (id),
    client_id  uuid          NOT NULL REFERENCES client (id),
    status     varchar(20)   NOT NULL CHECK (status IN
        ('PENDING', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    starts_at  timestamptz   NOT NULL,
    ends_at    timestamptz   NOT NULL,
    notes      varchar(1000),
    version    bigint        NOT NULL,
    created_at timestamptz   NOT NULL,
    updated_at timestamptz   NOT NULL,
    CONSTRAINT appointment_order CHECK (starts_at < ends_at)
);

COMMENT ON COLUMN appointment.ends_at IS 'Fim para o cliente, sem o intervalo de preparo';
CREATE INDEX appointment_unit_idx ON appointment (unit_id, starts_at);
CREATE INDEX appointment_client_idx ON appointment (client_id, starts_at);

CREATE TABLE appointment_item (
    id               uuid           PRIMARY KEY,
    appointment_id   uuid           NOT NULL REFERENCES appointment (id),
    position         integer        NOT NULL,
    service_id       uuid           NOT NULL REFERENCES service (id),
    professional_id  uuid           NOT NULL REFERENCES professional (id),
    price            numeric(12, 2) NOT NULL CHECK (price >= 0),
    duration_minutes integer        NOT NULL,
    buffer_minutes   integer        NOT NULL,
    starts_at        timestamptz    NOT NULL,
    ends_at          timestamptz    NOT NULL,
    busy_until       timestamptz    NOT NULL,
    occupies         boolean        NOT NULL,
    CONSTRAINT appointment_item_order CHECK (starts_at < ends_at AND ends_at <= busy_until),
    CONSTRAINT appointment_item_professional_free EXCLUDE USING gist (
        professional_id WITH =,
        tstzrange(starts_at, busy_until) WITH &&
    ) WHERE (occupies)
);

COMMENT ON COLUMN appointment_item.price IS 'Preço no momento da marcação, como a duração e o intervalo';
COMMENT ON COLUMN appointment_item.busy_until IS 'Fim para o profissional, com o intervalo de preparo';
COMMENT ON COLUMN appointment_item.occupies IS 'Falso quando o cancelamento ou a falta libera o horário';
CREATE INDEX appointment_item_appointment_idx ON appointment_item (appointment_id);

CREATE TABLE appointment_item_resource (
    item_id     uuid        NOT NULL REFERENCES appointment_item (id),
    resource_id uuid        NOT NULL REFERENCES resource (id),
    starts_at   timestamptz NOT NULL,
    busy_until  timestamptz NOT NULL,
    occupies    boolean     NOT NULL,
    PRIMARY KEY (item_id, resource_id),
    CONSTRAINT appointment_item_resource_free EXCLUDE USING gist (
        resource_id WITH =,
        tstzrange(starts_at, busy_until) WITH &&
    ) WHERE (occupies)
);

CREATE TABLE appointment_history (
    id             uuid         PRIMARY KEY,
    appointment_id uuid         NOT NULL REFERENCES appointment (id),
    occurred_at    timestamptz  NOT NULL,
    actor_id       uuid         REFERENCES app_user (id),
    event          varchar(20)  NOT NULL CHECK (event IN ('CREATED', 'RESCHEDULED', 'STATUS_CHANGED')),
    status         varchar(20)  NOT NULL,
    starts_at      timestamptz  NOT NULL,
    reason         varchar(300)
);

COMMENT ON TABLE appointment_history IS 'Situação e horário do agendamento depois de cada mudança';
CREATE INDEX appointment_history_idx ON appointment_history (appointment_id, occurred_at);

CREATE TABLE waitlist_entry (
    id              uuid        PRIMARY KEY,
    unit_id         uuid        NOT NULL REFERENCES unit (id),
    client_id       uuid        NOT NULL REFERENCES client (id),
    service_id      uuid        NOT NULL REFERENCES service (id),
    professional_id uuid        REFERENCES professional (id),
    first_date      date        NOT NULL,
    last_date       date        NOT NULL,
    day_period      varchar(10) NOT NULL CHECK (day_period IN ('ANY', 'MORNING', 'AFTERNOON', 'EVENING')),
    notes           varchar(300),
    version         bigint      NOT NULL,
    created_at      timestamptz NOT NULL,
    updated_at      timestamptz NOT NULL,
    CONSTRAINT waitlist_entry_order CHECK (first_date <= last_date)
);

COMMENT ON COLUMN waitlist_entry.professional_id IS 'Nulo quando qualquer profissional serve';
CREATE INDEX waitlist_entry_unit_idx ON waitlist_entry (unit_id, created_at);

INSERT INTO permission (code, description, admin_only) VALUES
    ('appointment:read', 'Ver a agenda', false),
    ('appointment:manage', 'Agendar, remarcar, cancelar e atender', false),
    ('appointment:own', 'Ver a própria agenda e atender os próprios clientes', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'appointment:read'),
    ('ADMIN', 'appointment:manage'),
    ('ADMIN', 'appointment:own'),
    ('MANAGER', 'appointment:read'),
    ('MANAGER', 'appointment:manage'),
    ('RECEPTIONIST', 'appointment:read'),
    ('RECEPTIONIST', 'appointment:manage'),
    ('PROFESSIONAL', 'appointment:own');
