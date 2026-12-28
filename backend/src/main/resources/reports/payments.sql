SELECT m.occurred_at AT TIME ZONE u.time_zone, c.name,
    CASE m.type WHEN 'SALE_PAYMENT' THEN 'Pagamento' WHEN 'SALE_REFUND' THEN 'Estorno' WHEN 'DEPOSIT' THEN 'Sinal'
        ELSE 'Crédito devolvido' END,
    CASE m.method WHEN 'CASH' THEN 'Dinheiro' WHEN 'PIX' THEN 'Pix' WHEN 'DEBIT_CARD' THEN 'Cartão de débito'
        WHEN 'CREDIT_CARD' THEN 'Cartão de crédito' WHEN 'BANK_TRANSFER' THEN 'Transferência'
        WHEN 'PAYMENT_LINK' THEN 'Link de pagamento' ELSE m.method END,
    u.name, m.amount
FROM money_movement m
JOIN unit u ON u.id = m.unit_id
LEFT JOIN sale s ON s.id = m.subject_id
LEFT JOIN appointment a ON a.id = m.subject_id
JOIN client c ON c.id = coalesce(s.client_id, a.client_id, m.subject_id)
WHERE m.type IN ('SALE_PAYMENT', 'SALE_REFUND', 'DEPOSIT', 'CREDIT_PAYOUT') AND m.unit_id IN (:units)
    AND m.occurred_at >= CAST(:from AS date) - 1 AND m.occurred_at < CAST(:to AS date) + 2
    AND CAST(m.occurred_at AT TIME ZONE u.time_zone AS date) BETWEEN :from AND :to
    AND (CAST(:client AS uuid) IS NULL OR c.id = :client)
ORDER BY m.occurred_at, m.id
