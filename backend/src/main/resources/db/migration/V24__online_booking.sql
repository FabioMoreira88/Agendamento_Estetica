ALTER TABLE appointment ADD COLUMN requested_at timestamptz;
COMMENT ON COLUMN appointment.requested_at IS 'Quando o cliente pediu o horário pelo aplicativo. Nulo quando não há pedido esperando a recepção';
CREATE INDEX appointment_requested_idx ON appointment (unit_id, starts_at) WHERE requested_at IS NOT NULL;

ALTER TABLE service ADD COLUMN online_booking boolean NOT NULL DEFAULT true;
COMMENT ON COLUMN service.online_booking IS 'Se o cliente vê e marca este serviço pelo aplicativo';

CREATE TABLE online_booking_setting (
    unit_id    uuid    PRIMARY KEY REFERENCES unit (id),
    enabled    boolean NOT NULL,
    lead_hours integer NOT NULL CHECK (lead_hours BETWEEN 0 AND 168),
    days_ahead integer NOT NULL CHECK (days_ahead BETWEEN 1 AND 365)
);
COMMENT ON TABLE online_booking_setting IS 'O que o cliente pode marcar sozinho em cada unidade. Sem linha, valem os valores iniciais';
COMMENT ON COLUMN online_booking_setting.lead_hours IS 'Antecedência mínima do pedido, para a recepção ter tempo de responder';
COMMENT ON COLUMN online_booking_setting.days_ahead IS 'Até quantos dias à frente a agenda fica aberta para o cliente';

INSERT INTO permission (code, description, admin_only) VALUES
    ('online-booking:manage', 'Definir o que os clientes marcam pelo aplicativo', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'online-booking:manage'),
    ('MANAGER', 'online-booking:manage');
