SELECT c.performed_on, p.name, c.description, u.name,
    CASE WHEN c.source IS NULL THEN 'Sem regra'
        WHEN c.type = 'PERCENT' THEN replace(trim_scale(c.value)::text, '.', ',') || '%'
        ELSE 'R$ ' || replace(c.value::numeric(12, 2)::text, '.', ',') END,
    c.base, c.amount, c.due, c.paid_out
FROM commission c
JOIN professional p ON p.id = c.professional_id
JOIN unit u ON u.id = c.unit_id
WHERE c.unit_id IN (:units) AND c.performed_on BETWEEN :from AND :to
    AND (CAST(:professional AS uuid) IS NULL OR c.professional_id = :professional)
    AND (CAST(:service AS uuid) IS NULL OR c.service_id = :service)
ORDER BY c.performed_on, p.name, c.id
