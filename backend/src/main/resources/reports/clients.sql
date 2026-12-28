WITH visits AS (
    SELECT a.client_id, count(*) FILTER (WHERE a.status = 'COMPLETED') AS completed,
        count(*) FILTER (WHERE a.status = 'NO_SHOW') AS missed,
        max(CAST(a.starts_at AT TIME ZONE u.time_zone AS date)) FILTER (WHERE a.status = 'COMPLETED') AS last_visit
    FROM appointment a
    JOIN unit u ON u.id = a.unit_id
    WHERE a.unit_id IN (:units) AND a.status IN ('COMPLETED', 'NO_SHOW')
        AND a.starts_at >= CAST(:from AS date) - 1 AND a.starts_at < CAST(:to AS date) + 2
        AND CAST(a.starts_at AT TIME ZONE u.time_zone AS date) BETWEEN :from AND :to
    AND (CAST(:client AS uuid) IS NULL OR a.client_id = :client)
    AND (CAST(:professional AS uuid) IS NULL AND CAST(:service AS uuid) IS NULL OR EXISTS (
        SELECT 1 FROM appointment_item f WHERE f.appointment_id = a.id
            AND (CAST(:professional AS uuid) IS NULL OR f.professional_id = :professional)
            AND (CAST(:service AS uuid) IS NULL OR f.service_id = :service)))
    GROUP BY a.client_id),
sold AS (
    SELECT r.client_id, sum(r.price - r.discount) AS net, count(DISTINCT r.appointment_id) AS visits
    FROM service_revenue r
    WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL OR r.professional_id = :professional)
    AND (CAST(:service AS uuid) IS NULL OR r.service_id = :service)
    GROUP BY r.client_id)
SELECT c.name, c.phone, v.completed, v.missed, v.last_visit, coalesce(s.net, 0), round(s.net / s.visits, 2),
    (SELECT coalesce(sum(o.total - o.paid), 0) FROM sale o WHERE o.client_id = c.id AND o.unit_id IN (:units))
FROM visits v
JOIN client c ON c.id = v.client_id
LEFT JOIN sold s ON s.client_id = v.client_id
ORDER BY coalesce(s.net, 0) DESC, c.name, c.id
