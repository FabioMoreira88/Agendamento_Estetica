-- Telefone, CEP e documento ficam sem pontuação, e as telas põem a máscara. O telefone perde também o código do
-- Brasil. O de outro país mantém o + na frente. É a mesma regra de PhoneFormat.normalize.
CREATE FUNCTION pg_temp.plain_phone(phone text) RETURNS text LANGUAGE sql IMMUTABLE AS $$
    SELECT CASE
        WHEN digits = '' THEN NULL
        WHEN digits LIKE '55%' AND (with_country OR length(digits) > 11) THEN substr(digits, 3)
        WHEN with_country THEN '+' || digits
        ELSE digits
    END
    FROM (SELECT regexp_replace(phone, '[^0-9]', '', 'g') AS digits, btrim(phone) LIKE '+%' AS with_country) AS number
$$;

UPDATE app_user SET phone = pg_temp.plain_phone(phone) WHERE phone IS NOT NULL;
UPDATE professional SET phone = pg_temp.plain_phone(phone) WHERE phone IS NOT NULL;
UPDATE unit
SET phone = pg_temp.plain_phone(phone), address_postal_code = replace(address_postal_code, '-', '')
WHERE phone IS NOT NULL OR address_postal_code IS NOT NULL;
UPDATE client
SET phone = pg_temp.plain_phone(phone),
    whatsapp = pg_temp.plain_phone(whatsapp),
    address_postal_code = replace(address_postal_code, '-', '')
WHERE phone IS NOT NULL OR whatsapp IS NOT NULL OR address_postal_code IS NOT NULL;
UPDATE supplier
SET phone = pg_temp.plain_phone(phone),
    document = nullif(upper(regexp_replace(document, '[^0-9A-Za-z]', '', 'g')), '')
WHERE phone IS NOT NULL OR document IS NOT NULL;

COMMENT ON COLUMN supplier.document IS 'CNPJ ou CPF, sem pontuação. O CNPJ novo também tem letras';
