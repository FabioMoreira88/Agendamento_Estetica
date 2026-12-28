CREATE VIEW service_revenue AS
SELECT s.unit_id, u.name AS unit, CAST(s.created_at AT TIME ZONE u.time_zone AS date) AS day, s.client_id,
    s.appointment_id, si.service_id, si.professional_id, si.price, si.discount, false AS packaged
FROM sale s
JOIN sale_item si ON si.sale_id = s.id
JOIN unit u ON u.id = s.unit_id
WHERE s.package_id IS NULL
UNION ALL
SELECT ps.unit_id, u.name, ps.used_on, a.client_id, ps.appointment_id, ps.service_id, ps.professional_id, ps.value,
    CAST(0 AS numeric(12, 2)), true
FROM package_session ps
JOIN appointment a ON a.id = ps.appointment_id
JOIN unit u ON u.id = ps.unit_id;

COMMENT ON VIEW service_revenue IS 'Receita de cada serviço atendido, avulso ou de pacote, no dia em que os indicadores a contam';

INSERT INTO permission (code, description, admin_only) VALUES
    ('report:read', 'Ver e baixar relatórios', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'report:read'),
    ('MANAGER', 'report:read');
