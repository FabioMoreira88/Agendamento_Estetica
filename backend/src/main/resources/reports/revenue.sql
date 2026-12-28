WITH days AS (
    SELECT r.day, r.unit, count(DISTINCT r.appointment_id) AS visits,
        coalesce(sum(r.price) FILTER (WHERE NOT r.packaged), 0) AS prices,
        coalesce(sum(r.price) FILTER (WHERE r.packaged), 0) AS sessions, 0 AS kept, sum(r.discount) AS discounts
    FROM service_revenue r
    WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL OR r.professional_id = :professional)
    AND (CAST(:service AS uuid) IS NULL OR r.service_id = :service)
    GROUP BY r.day, r.unit
    UNION ALL
    SELECT CAST(d.settled_at AT TIME ZONE u.time_zone AS date), u.name, 0, 0, 0, d.amount, 0
    FROM deposit d
    JOIN unit u ON u.id = d.unit_id
    WHERE d.status = 'KEPT' AND d.unit_id IN (:units)
        AND CAST(:professional AS uuid) IS NULL AND CAST(:service AS uuid) IS NULL
        AND d.settled_at >= CAST(:from AS date) - 1 AND d.settled_at < CAST(:to AS date) + 2
        AND CAST(d.settled_at AT TIME ZONE u.time_zone AS date) BETWEEN :from AND :to)
SELECT day, unit, sum(visits), sum(prices), sum(sessions), sum(kept), sum(discounts),
    sum(prices + sessions + kept - discounts)
FROM days
GROUP BY day, unit
ORDER BY day, unit
