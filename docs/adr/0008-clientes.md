# 8. Clientes e consentimentos

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Alcance:** o cadastro é único na empresa. Quem tem `client:read` em qualquer unidade vê todos os clientes. O Profissional não tem essa permissão por padrão e verá só quem ele atende, pela agenda.
- **Repetição:** o CPF é opcional e único. Telefone repetido é só um aviso (`DUPLICATE_PHONE`), que a pessoa confirma com `allowDuplicatePhone`, porque uma família pode usar o mesmo número. A comparação ignora pontuação e o código 55.
- **Termos:** cada texto publicado é uma versão que o banco não deixa mudar nem apagar. O sistema não traz textos prontos, porque eles precisam de revisão jurídica.
- **Consentimento:** há no máximo um vigente por tipo. Aceitar uma versão nova encerra a anterior, e a retirada guarda o período em que valeu.
- **Auditoria:** grava só os nomes dos campos alterados, porque nunca é apagada. Os registros de clientes não pertencem a uma unidade, então só quem consulta a empresa inteira os vê.
- **Saúde:** nenhum campo é próprio para dados de saúde. A ficha terá módulo, permissão e registro de leitura próprios, depois do calendário, por decisão de Fabio.

## Consequências

A política de retenção e a anonimização a pedido ainda dependem de prazos definidos por um advogado. Até lá, clientes só são desativados.
