CREATE TABLE unit (
    id                  uuid        PRIMARY KEY,
    name                citext      NOT NULL CONSTRAINT unit_name_length CHECK (length(name) BETWEEN 1 AND 120),
    phone               varchar(20),
    time_zone           varchar(64) NOT NULL,
    address_postal_code varchar(9),
    address_street      varchar(200),
    address_number      varchar(20),
    address_complement  varchar(100),
    address_district    varchar(100),
    address_city        varchar(100),
    address_state       varchar(2),
    active              boolean     NOT NULL,
    version             bigint      NOT NULL,
    created_at          timestamptz NOT NULL,
    updated_at          timestamptz NOT NULL,
    CONSTRAINT unit_name_key UNIQUE (name)
);

CREATE TABLE audit_log (
    id          uuid        PRIMARY KEY,
    occurred_at timestamptz NOT NULL,
    actor_id    uuid,
    unit_id     uuid        REFERENCES unit (id),
    action      varchar(60) NOT NULL,
    entity_type varchar(60) NOT NULL,
    entity_id   uuid,
    changes     jsonb       NOT NULL
);

CREATE INDEX audit_log_occurred_at_idx ON audit_log (occurred_at DESC, id DESC);
CREATE INDEX audit_log_entity_idx ON audit_log (entity_type, entity_id, occurred_at DESC);
CREATE INDEX audit_log_actor_idx ON audit_log (actor_id, occurred_at DESC);
CREATE INDEX audit_log_unit_idx ON audit_log (unit_id, occurred_at DESC);

-- A auditoria só recebe inclusões, mesmo que um erro no código tente alterá-la.
CREATE FUNCTION reject_audit_log_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'audit_log só aceita inclusões';
END;
$$;

CREATE TRIGGER audit_log_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_log
    FOR EACH STATEMENT EXECUTE FUNCTION reject_audit_log_change();
