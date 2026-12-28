WITH visits AS (
    SELECT i.professional_id, u.id AS unit_id, u.name AS unit,
        count(DISTINCT a.id) FILTER (WHERE a.status = 'COMPLETED') AS completed,
        count(DISTINCT a.id) FILTER (WHERE a.status = 'NO_SHOW') AS missed
    FROM appointment a
    JOIN unit u ON u.id = a.unit_id
    JOIN appointment_item i ON i.appointment_id = a.id
    WHERE a.unit_id IN (:units) AND a.starts_at >= CAST(:from AS date) - 1 AND a.starts_at < CAST(:to AS date) + 2
        AND CAST(a.starts_at AT TIME ZONE u.time_zone AS date) BETWEEN :from AND :to
    GROUP BY i.professional_id, u.id, u.name),
sold AS (
    SELECT r.professional_id, r.unit_id, r.unit, count(*) AS services, count(DISTINCT r.appointment_id) AS visits,
        sum(r.price - r.discount) AS net
    FROM service_revenue r
    WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    GROUP BY r.professional_id, r.unit_id, r.unit),
earned AS (
    SELECT c.professional_id, c.unit_id, sum(c.amount) AS amount FROM commission c
    WHERE c.unit_id IN (:units) AND c.performed_on BETWEEN :from AND :to
    GROUP BY c.professional_id, c.unit_id)
SELECT p.name, unit, coalesce(v.completed, 0), coalesce(v.missed, 0), coalesce(s.services, 0), coalesce(s.net, 0),
    round(s.net / s.visits, 2), coalesce(e.amount, 0)
FROM visits v
FULL JOIN sold s USING (professional_id, unit_id, unit)
LEFT JOIN earned e USING (professional_id, unit_id)
JOIN professional p ON p.id = professional_id
WHERE (CAST(:professional AS uuid) IS NULL OR p.id = :professional)
    AND (v.completed > 0 OR v.missed > 0 OR s.services > 0)
ORDER BY coalesce(s.net, 0) DESC, p.name, unit
