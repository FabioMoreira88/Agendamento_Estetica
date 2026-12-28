SELECT coalesce(sum(p.amount) FILTER (WHERE p.due_on BETWEEN :from AND :to), 0) AS expenses,
    coalesce(sum(p.amount) FILTER (WHERE p.due_on BETWEEN :from AND :to AND p.status <> 'PAID'), 0) AS payable,
    coalesce(sum(p.amount) FILTER (
        WHERE p.status <> 'PAID' AND p.due_on < CAST(now() AT TIME ZONE u.time_zone AS date)), 0) AS overdue
FROM payable p
JOIN unit u ON u.id = p.unit_id
WHERE p.unit_id IN (:units) AND p.status <> 'CANCELLED'
