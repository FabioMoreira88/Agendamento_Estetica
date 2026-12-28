SELECT r.day, s.name, p.name, c.name, r.unit, CASE WHEN r.packaged THEN 'Pacote' ELSE 'Avulso' END,
    r.price, r.discount, r.price - r.discount
FROM service_revenue r
JOIN appointment a ON a.id = r.appointment_id AND a.status = 'COMPLETED'
JOIN service s ON s.id = r.service_id
JOIN professional p ON p.id = r.professional_id
JOIN client c ON c.id = r.client_id
WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL OR r.professional_id = :professional)
    AND (CAST(:service AS uuid) IS NULL OR r.service_id = :service)
    AND (CAST(:client AS uuid) IS NULL OR r.client_id = :client)
ORDER BY r.day, s.name, c.name, r.appointment_id
