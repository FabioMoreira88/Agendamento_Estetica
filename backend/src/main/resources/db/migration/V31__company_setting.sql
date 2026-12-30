CREATE TABLE company_setting (
    id                  smallint PRIMARY KEY CHECK (id = 1),
    commissions_enabled boolean  NOT NULL
);

COMMENT ON TABLE company_setting IS 'Configurações da empresa inteira, sempre em uma linha só';
COMMENT ON COLUMN company_setting.commissions_enabled IS 'Se um serviço concluído gera comissão. O que já foi gerado não muda';

INSERT INTO company_setting (id, commissions_enabled) VALUES (1, true);
