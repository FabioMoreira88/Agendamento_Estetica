SELECT origin, client, unit, sold_on, due_on, total, received, total - received AS missing
FROM (
    SELECT CASE WHEN s.package_id IS NULL THEN 'Atendimento' ELSE 'Pacote' END AS origin, c.name AS client,
        u.name AS unit, CAST(s.created_at AT TIME ZONE u.time_zone AS date) AS sold_on, CAST(NULL AS date) AS due_on,
        s.total, s.paid AS received
    FROM sale s
    JOIN unit u ON u.id = s.unit_id
    JOIN client c ON c.id = s.client_id
    WHERE s.total > s.paid AND s.unit_id IN (:units) AND (CAST(:client AS uuid) IS NULL OR s.client_id = :client)
    UNION ALL
    SELECT 'Cartão, parcela ' || r.installment || ' de ' || r.installments, c.name, u.name,
        CAST(r.sold_at AT TIME ZONE u.time_zone AS date), r.due_on, r.gross - r.refunded - r.fee, 0
    FROM card_receivable r
    JOIN unit u ON u.id = r.unit_id
    LEFT JOIN sale s ON s.id = r.subject_id
    LEFT JOIN appointment a ON a.id = r.subject_id
    JOIN client c ON c.id = coalesce(s.client_id, a.client_id)
    WHERE r.settlement_id IS NULL AND r.gross > r.refunded AND r.unit_id IN (:units)
        AND (CAST(:client AS uuid) IS NULL OR c.id = :client)) open
ORDER BY coalesce(due_on, sold_on), client, origin
