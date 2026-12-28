# 25. Painel gerencial e metas

Data: 2026-12-28. Situação: aceita.

## Decisão

- **No módulo `reports`:** o painel é mais uma leitura que cruza módulos, como no ADR 0024. O faturamento e o que falta receber usam as consultas dos relatórios, e o dinheiro que entrou e saiu vem do fluxo de caixa.
- **Comparação:** o faturamento é comparado com a mesma quantidade de dias logo antes do período. Se ele ainda não acabou, contam só os dias até hoje, para não comparar meio mês com um mês inteiro.
- **Filtros:** profissional e serviço filtram faturamento, agendamentos e listas. As contas da unidade somem nesse caso, porque não pertencem a um só.
- **Agendamentos pela data marcada, faturamento pelo atendimento:** cada número segue o relatório de mesmo nome.
- **Acesso:** `report:read` e também as permissões de fluxo de caixa, contas a pagar, comissões e agendamentos, na mesma unidade. O painel aparece inteiro ou não aparece.
- **Metas:** cada profissional pode ter, em cada unidade, uma meta mensal de faturamento e uma de atendimentos. Ela vale do mês escolhido em diante, até a próxima. A de um mês que já passou não muda. Quem gerencia o profissional a define.
- **Cumprimento:** usa o faturamento com desconto e com sessões de pacote, a mesma base da comissão. O percentual é arredondado para baixo.
- **Gráficos:** Recharts, com o período em colunas e a mesma informação em tabela. As listas usam barras em HTML, sempre com o valor escrito.

## Consequências

O painel é calculado a cada consulta. Se ficar lento com anos de dados, o próximo passo é guardar o faturamento somado por dia.

A meta não muda a comissão nem gera bônus. O profissional ainda não vê a própria meta.
