WITH sold AS (
    SELECT r.professional_id, r.unit_id, count(DISTINCT r.appointment_id) AS appointments,
        sum(r.price - r.discount) AS revenue
    FROM service_revenue r
    WHERE r.unit_id IN (:units) AND r.day BETWEEN :from AND :to
    GROUP BY r.professional_id, r.unit_id),
team AS (
    SELECT pu.professional_id, pu.unit_id
    FROM professional_unit pu
    JOIN professional p ON p.id = pu.professional_id
    WHERE p.active AND pu.unit_id IN (:units)
    UNION
    SELECT professional_id, unit_id FROM sold)
SELECT p.id AS professional_id, p.name AS professional, u.id AS unit_id, u.name AS unit,
    coalesce(sold.revenue, 0) AS revenue, g.revenue AS revenue_goal,
    coalesce(sold.appointments, 0) AS appointments, g.appointments AS appointments_goal
FROM team
JOIN professional p ON p.id = team.professional_id
JOIN unit u ON u.id = team.unit_id
LEFT JOIN sold ON sold.professional_id = p.id AND sold.unit_id = u.id
LEFT JOIN LATERAL (
    SELECT pg.revenue, pg.appointments
    FROM professional_goal pg
    WHERE pg.professional_id = p.id AND pg.unit_id = u.id AND pg.starts_on <= :from
    ORDER BY pg.starts_on DESC
    LIMIT 1) g ON true
ORDER BY p.name, u.name, p.id
