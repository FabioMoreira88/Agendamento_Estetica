SELECT a.starts_at AT TIME ZONE u.time_zone, c.name, i.services, i.professionals, u.name,
    CASE a.status WHEN 'PENDING' THEN 'Pendente' WHEN 'CONFIRMED' THEN 'Confirmado'
        WHEN 'IN_PROGRESS' THEN 'Em atendimento' WHEN 'COMPLETED' THEN 'Concluído' WHEN 'CANCELLED' THEN 'Cancelado'
        ELSE 'Falta' END, i.price
FROM appointment a
JOIN unit u ON u.id = a.unit_id
JOIN client c ON c.id = a.client_id
CROSS JOIN LATERAL (
    SELECT string_agg(s.name, ', ' ORDER BY ai.position) AS services,
        string_agg(DISTINCT p.name, ', ') AS professionals, sum(ai.price) AS price
    FROM appointment_item ai
    JOIN service s ON s.id = ai.service_id
    JOIN professional p ON p.id = ai.professional_id
    WHERE ai.appointment_id = a.id) i
WHERE a.unit_id IN (:units) AND a.starts_at >= CAST(:from AS date) - 1 AND a.starts_at < CAST(:to AS date) + 2
    AND CAST(a.starts_at AT TIME ZONE u.time_zone AS date) BETWEEN :from AND :to
    AND (CAST(:client AS uuid) IS NULL OR a.client_id = :client)
    AND (CAST(:professional AS uuid) IS NULL AND CAST(:service AS uuid) IS NULL OR EXISTS (
        SELECT 1 FROM appointment_item f WHERE f.appointment_id = a.id
            AND (CAST(:professional AS uuid) IS NULL OR f.professional_id = :professional)
            AND (CAST(:service AS uuid) IS NULL OR f.service_id = :service)))
ORDER BY a.starts_at, a.id
