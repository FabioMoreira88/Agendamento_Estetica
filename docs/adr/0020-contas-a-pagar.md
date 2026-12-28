# 20. Contas a pagar

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Uma conta por vencimento:** cada conta tem unidade, categoria, valor, vencimento e, se houver, fornecedor. Uma despesa que se repete vira uma conta por mês, até 60, ligadas entre si. Cada uma tem o valor inteiro e pode ser mudada sozinha.
- **Mês da despesa:** separado do vencimento, porque o aluguel de janeiro pode vencer em fevereiro. O fluxo de caixa usa o dia do pagamento, e os indicadores usam o mês da despesa.
- **Fornecedores e categorias:** são da empresa inteira. Categorias são fixas ou variáveis, para a margem de contribuição. Só quem tem a permissão em todas as unidades muda uma categoria.
- **Pagamento:** único por conta, com o valor pago de fato, que pode ter juros ou desconto. Pode ser desfeito, com motivo, e a conta reabre. O pagamento desfeito continua registrado.
- **Histórico:** conta paga ou cancelada não muda, e nenhuma pode ser apagada. O banco impede as duas coisas.
- **Situação vencida:** calculada pelo dia no fuso da unidade, sem ser gravada.
- **Comissões:** ficam no próprio módulo e não são lançadas aqui, para não contar duas vezes.
- **Auditoria:** do fornecedor, guarda só os nomes dos campos alterados, porque ele pode ser uma pessoa. A descrição da conta é guardada.
- **Acesso:** `payable:manage`, para administrador e gerente.

## Consequências

O sistema registra o pagamento, mas não transfere dinheiro. Se o valor sair do caixa, é preciso registrar uma sangria.

Pagar uma conta em partes não é possível. É preciso reduzir o valor e registrar outra conta com o restante.

Despesas por tempo indeterminado precisam ser registradas de novo quando os meses criados acabarem.
