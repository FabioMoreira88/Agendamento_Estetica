SELECT p.name, pc.name, u.name, b.quantity,
    CASE p.measure WHEN 'MILLILITER' THEN 'ml' WHEN 'GRAM' THEN 'g' ELSE 'un' END, b.minimum, b.average_cost,
    round(greatest(b.quantity, 0) * b.average_cost, 2),
    (SELECT min(l.expires_on) FROM stock_lot l WHERE l.balance_id = b.id AND l.quantity > 0)
FROM stock_balance b
JOIN product p ON p.id = b.product_id
JOIN product_category pc ON pc.id = p.category_id
JOIN unit u ON u.id = b.unit_id
WHERE b.unit_id IN (:units) AND (p.active OR b.quantity <> 0)
ORDER BY p.name, u.name
