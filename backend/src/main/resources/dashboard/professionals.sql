SELECT p.id, p.name, count(DISTINCT r.appointment_id) AS appointments, sum(r.price - r.discount) AS revenue
FROM service_revenue r
JOIN professional p ON p.id = r.professional_id
WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL OR r.professional_id = :professional)
    AND (CAST(:service AS uuid) IS NULL OR r.service_id = :service)
GROUP BY p.id, p.name
ORDER BY revenue DESC, p.name
LIMIT 5
