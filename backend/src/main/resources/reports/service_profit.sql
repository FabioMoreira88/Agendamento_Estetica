WITH sold AS (
    SELECT r.service_id, count(*) AS quantity, sum(r.price - r.discount) AS net
    FROM service_revenue r
    WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
        AND (CAST(:service AS uuid) IS NULL OR r.service_id = :service)
    GROUP BY r.service_id),
result AS (
    SELECT s.name, sold.quantity, sold.net,
        (SELECT coalesce(sum(c.amount), 0) FROM commission c
            WHERE c.service_id = s.id AND c.unit_id IN (:units) AND c.performed_on BETWEEN :from AND :to) AS commissions,
        CASE WHEN EXISTS (SELECT 1 FROM service_product sp WHERE sp.service_id = s.id)
            THEN (SELECT coalesce(sum(m.cost), 0) FROM stock_movement m
                JOIN stock_operation o ON o.id = m.operation_id
                WHERE m.service_id = s.id AND o.unit_id IN (:units) AND o.happened_on BETWEEN :from AND :to)
            ELSE coalesce(s.estimated_cost, 0) * sold.quantity END AS products
    FROM sold
    JOIN service s ON s.id = sold.service_id)
SELECT name, quantity, net, commissions, products, net - commissions - products,
    round((net - commissions - products) * 100 / nullif(net, 0), 1)
FROM result
ORDER BY net - commissions - products DESC, name
