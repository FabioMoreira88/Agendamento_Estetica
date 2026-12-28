-- O perfil Profissional começa sem ela. Cada estabelecimento decide se ele fecha a própria agenda.
INSERT INTO permission (code, description, admin_only) VALUES
    ('schedule-block:own', 'Bloquear a própria agenda', false);

INSERT INTO role_permission (role_code, permission_code) VALUES
    ('ADMIN', 'schedule-block:own');
