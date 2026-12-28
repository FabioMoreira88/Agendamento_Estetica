CREATE TABLE professional_goal (
    id              uuid           PRIMARY KEY,
    professional_id uuid           NOT NULL REFERENCES professional (id),
    unit_id         uuid           NOT NULL REFERENCES unit (id),
    starts_on       date           NOT NULL CHECK (extract(day FROM starts_on) = 1),
    revenue         numeric(12, 2) CHECK (revenue > 0),
    appointments    integer        CHECK (appointments > 0),
    version         bigint         NOT NULL,
    created_at      timestamptz    NOT NULL,
    updated_at      timestamptz    NOT NULL,
    CONSTRAINT professional_goal_key UNIQUE (professional_id, unit_id, starts_on)
);

COMMENT ON TABLE professional_goal IS
    'Meta de cada mês, que vale a partir de starts_on até a próxima. Sem nenhum valor, encerra a anterior';
CREATE INDEX professional_goal_unit_idx ON professional_goal (unit_id);
