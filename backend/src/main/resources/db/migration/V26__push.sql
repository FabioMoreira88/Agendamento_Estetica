CREATE TABLE push_device (
    session_id uuid         PRIMARY KEY REFERENCES user_session (id),
    user_id    uuid         NOT NULL REFERENCES app_user (id),
    token      varchar(130) NOT NULL CONSTRAINT push_device_token_key UNIQUE
);

COMMENT ON TABLE push_device IS 'Celulares em que os clientes ativaram os avisos do aplicativo';
COMMENT ON COLUMN push_device.session_id IS 'Quando a pessoa sai da conta, o celular deixa de receber';
CREATE INDEX push_device_user_idx ON push_device (user_id);

CREATE TABLE push_ticket (
    id         varchar(100) PRIMARY KEY,
    message_id uuid         NOT NULL,
    token      varchar(130) NOT NULL,
    sent_at    timestamptz  NOT NULL
);

COMMENT ON TABLE push_ticket IS 'Avisos aceitos pelo Expo que ainda não se sabe se a Apple ou o Google aceitaram. Some em até 24 horas';
CREATE INDEX push_ticket_sent_idx ON push_ticket (sent_at);
CREATE INDEX push_ticket_message_idx ON push_ticket (message_id);

ALTER TABLE notification_setting ADD COLUMN app_enabled boolean NOT NULL DEFAULT false;
