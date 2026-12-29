-- O administrador decide o que todo cliente pode fazer. O perfil continua sem nenhuma permissão até ele marcar alguma.
UPDATE role SET editable = true WHERE code = 'CLIENT';
