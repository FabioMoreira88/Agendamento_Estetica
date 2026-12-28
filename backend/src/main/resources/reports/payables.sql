SELECT p.due_on, p.description, e.name, s.name, u.name,
    CASE WHEN p.status = 'PAID' THEN 'Paga'
        WHEN p.due_on < CAST(now() AT TIME ZONE u.time_zone AS date) THEN 'Atrasada' ELSE 'Em aberto' END,
    p.amount, pp.paid_on, pp.amount
FROM payable p
JOIN unit u ON u.id = p.unit_id
JOIN expense_category e ON e.id = p.category_id
LEFT JOIN supplier s ON s.id = p.supplier_id
LEFT JOIN payable_payment pp ON pp.payable_id = p.id AND pp.reversed_at IS NULL
WHERE p.status <> 'CANCELLED' AND p.unit_id IN (:units) AND p.due_on BETWEEN :from AND :to
ORDER BY p.due_on, p.id
