CREATE TABLE client_account (
    client_id uuid        PRIMARY KEY REFERENCES client (id),
    user_id   uuid        NOT NULL REFERENCES app_user (id),
    main      boolean     NOT NULL,
    linked_at timestamptz NOT NULL,
    linked_by uuid        REFERENCES app_user (id)
);

COMMENT ON TABLE client_account IS 'Cadastros que uma conta do aplicativo alcança';
COMMENT ON COLUMN client_account.main IS 'O cadastro que recebe os próximos agendamentos da conta';
COMMENT ON COLUMN client_account.linked_by IS 'Nulo no cadastro criado junto com a conta';
CREATE INDEX client_account_user_idx ON client_account (user_id);
CREATE UNIQUE INDEX client_account_main_key ON client_account (user_id) WHERE main;

CREATE TABLE client_account_rejection (
    user_id     uuid        NOT NULL REFERENCES app_user (id),
    client_id   uuid        NOT NULL REFERENCES client (id),
    rejected_at timestamptz NOT NULL,
    rejected_by uuid        NOT NULL REFERENCES app_user (id),
    PRIMARY KEY (user_id, client_id)
);

COMMENT ON TABLE client_account_rejection IS 'Cadastros parecidos que a equipe disse serem de outra pessoa';

ALTER TABLE client ADD COLUMN deletion_requested_at timestamptz;
COMMENT ON COLUMN client.deletion_requested_at IS
    'Quando a pessoa excluiu a conta. O histórico fica pelo prazo que a lei exige, e a gerência decide o que apagar';
CREATE INDEX client_email_idx ON client (lower(email));
