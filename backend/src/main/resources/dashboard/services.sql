SELECT s.id, s.name, count(*) AS quantity, sum(r.price - r.discount) AS revenue
FROM service_revenue r
JOIN service s ON s.id = r.service_id
WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL OR r.professional_id = :professional)
    AND (CAST(:service AS uuid) IS NULL OR r.service_id = :service)
GROUP BY s.id, s.name
ORDER BY quantity DESC, revenue DESC, s.name
LIMIT 5
