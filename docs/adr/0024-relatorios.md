# 24. Relatórios

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Um módulo só de leitura:** `reports` lê as tabelas dos outros módulos com SQL, em `resources/reports`. É a única exceção à regra de cada módulo consultar só as próprias tabelas, porque um relatório cruza vários módulos e soma milhares de linhas. Ele não grava nada além da auditoria.
- **Mesmo cálculo das telas:** a visão `service_revenue` reúne os serviços avulsos e as sessões de pacote com a data e o valor usados nos indicadores. Um teste compara os dois. O fluxo de caixa vem do próprio financeiro, por `CashFlowLedger`.
- **Tela e arquivo iguais:** a tela, o Excel e o PDF saem da mesma consulta, com os mesmos filtros e totais. O navegador só mostra.
- **Acesso:** `report:read`, para administrador e gerente. Cada relatório exige também a permissão de quem já vê aqueles dados nas outras telas, em cada unidade.
- **Filtros:** um filtro que o relatório não aceita é recusado, em vez de ignorado. Contas a receber e estoque mostram a posição de hoje e não têm período.
- **Limites:** até um ano, 20 mil linhas, e 3 mil em PDF. Acima disso, a API pede um período menor.
- **Auditoria:** cada arquivo baixado registra quem baixou, qual relatório e com quais filtros. O nome do cliente filtrado não é gravado.
- **Bibliotecas:** fastexcel para Excel, por usar pouca memória, e OpenPDF 3 para PDF, a última versão que roda no Java 21. O arquivo do fastexcel é regravado pelo Java, porque o LibreOffice não abre o original.

## Consequências

Mudar uma tabela de outro módulo pode quebrar uma consulta. Um teste abre e exporta todos os relatórios.

O resultado de um serviço desconta a comissão e os produtos. Os produtos usam o que foi baixado do estoque ou, se o serviço não tem produtos ligados, o custo estimado no cadastro. Aluguel, salários e taxas de cartão não entram, então a soma não é o lucro dos indicadores.

Um arquivo baixado sai do controle do sistema. Quem baixa responde por guardar e apagar os dados pessoais que ele contém.
