SELECT count(*) AS total,
    count(*) FILTER (WHERE a.status = 'PENDING') AS pending,
    count(*) FILTER (WHERE a.status = 'CONFIRMED') AS confirmed,
    count(*) FILTER (WHERE a.status = 'IN_PROGRESS') AS in_progress,
    count(*) FILTER (WHERE a.status = 'COMPLETED') AS completed,
    count(*) FILTER (WHERE a.status = 'CANCELLED') AS cancelled,
    count(*) FILTER (WHERE a.status = 'NO_SHOW') AS no_show
FROM appointment a
JOIN unit u ON u.id = a.unit_id
WHERE a.unit_id IN (:units) AND a.starts_at >= CAST(:from AS date) - 1 AND a.starts_at < CAST(:to AS date) + 2
    AND CAST(a.starts_at AT TIME ZONE u.time_zone AS date) BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL AND CAST(:service AS uuid) IS NULL OR EXISTS (
        SELECT 1 FROM appointment_item i WHERE i.appointment_id = a.id
            AND (CAST(:professional AS uuid) IS NULL OR i.professional_id = :professional)
            AND (CAST(:service AS uuid) IS NULL OR i.service_id = :service)))
