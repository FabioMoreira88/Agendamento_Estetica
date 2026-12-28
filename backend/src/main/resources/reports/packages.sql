SELECT cp.sold_on, c.name, cp.name, u.name,
    CASE WHEN cp.cancelled_at IS NOT NULL THEN 'Cancelado' WHEN i.used = i.sessions THEN 'Concluído'
        WHEN cp.expires_on < CAST(now() AT TIME ZONE u.time_zone AS date) THEN 'Vencido' ELSE 'Ativo' END,
    cp.expires_on, i.sessions, i.used, CASE WHEN cp.cancelled_at IS NULL THEN i.sessions - i.used ELSE 0 END,
    s.total, s.paid, s.total - s.paid
FROM client_package cp
JOIN unit u ON u.id = cp.unit_id
JOIN client c ON c.id = cp.client_id
JOIN sale s ON s.package_id = cp.id
CROSS JOIN LATERAL (
    SELECT sum(pi.sessions) AS sessions, sum(pi.used) AS used FROM package_item pi WHERE pi.package_id = cp.id) i
WHERE cp.unit_id IN (:units) AND cp.sold_on BETWEEN :from AND :to
    AND (CAST(:client AS uuid) IS NULL OR cp.client_id = :client)
    AND (CAST(:service AS uuid) IS NULL OR EXISTS (
        SELECT 1 FROM package_item f WHERE f.package_id = cp.id AND f.service_id = :service))
ORDER BY cp.sold_on, cp.id
