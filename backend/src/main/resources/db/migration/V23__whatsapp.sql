ALTER TABLE client ADD COLUMN whatsapp_notices boolean NOT NULL DEFAULT false;
COMMENT ON COLUMN client.whatsapp_notices IS 'Se o cliente aceitou receber avisos pelo WhatsApp. A Meta exige o aceite antes do envio';

ALTER TABLE notification_setting ADD COLUMN whatsapp_enabled boolean NOT NULL DEFAULT false;

ALTER TABLE notification
    ADD COLUMN text        varchar(40),
    ADD COLUMN text_values text[];
COMMENT ON COLUMN notification.text IS 'O texto usado. O WhatsApp recebe o nome dele e os valores, e não a frase pronta. Vazio nos avisos anteriores ao WhatsApp';

ALTER TABLE notification_delivery ADD COLUMN delivered_at timestamptz;
COMMENT ON COLUMN notification_delivery.delivered_at IS 'Quando chegou ao aparelho. Só alguns canais informam';
