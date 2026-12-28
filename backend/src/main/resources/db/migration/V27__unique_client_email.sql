ALTER TABLE client_account ADD COLUMN already_existed boolean NOT NULL DEFAULT false;
COMMENT ON COLUMN client_account.already_existed IS
    'O cadastro já existia quando a conta foi criada, com o mesmo e-mail';

-- O e-mail passa a identificar o cliente. Entre os cadastros repetidos, fica com ele o principal de uma conta, ou o mais
-- antigo em uso. Os outros não são apagados, porque podem ter histórico, e a observação diz qual era o e-mail.
WITH ranked AS (
    SELECT c.id, coalesce(NOT a.main, false) AS hidden,
        row_number() OVER (
            PARTITION BY lower(c.email)
            ORDER BY (a.main IS TRUE) DESC, (a.main IS NULL) DESC, c.active DESC, c.created_at, c.id) AS position
    FROM client c
    LEFT JOIN client_account a ON a.client_id = c.id
    WHERE c.email IS NOT NULL
)
UPDATE client c
SET email = NULL,
    notes = CASE WHEN r.hidden THEN c.notes
        ELSE left(concat_ws(E'\n', 'O e-mail ' || c.email || ' ficou em outro cadastro.', c.notes), 2000) END,
    version = c.version + 1
FROM ranked r
WHERE r.id = c.id AND r.position > 1;

DROP INDEX client_email_idx;
CREATE UNIQUE INDEX client_email_key ON client (lower(email));
