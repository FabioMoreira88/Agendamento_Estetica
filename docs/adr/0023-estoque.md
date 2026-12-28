# 23. Estoque

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Produtos da empresa, saldo da unidade:** nome, categoria e medida valem em todas as unidades. Saldo, custo médio, estoque mínimo e lotes são de cada uma.
- **Medida:** unidade, mililitro ou grama, com até três casas. Não muda depois da primeira movimentação.
- **Histórico que não muda:** cada entrada, saída, contagem ou consumo grava uma `stock_operation` com uma `stock_movement` por produto ou lote. O banco recusa alterar ou apagar as duas.
- **Saldo guardado:** `stock_balance` é o resultado das movimentações e a linha travada a cada mudança. Cada movimentação guarda o saldo e o custo médio que ficaram depois dela.
- **Custo médio:** só as entradas mudam o custo médio, pelo valor pago. As saídas usam o custo do momento.
- **Consumo:** cada serviço tem uma lista de produtos e quantidades, baixada quando o atendimento é concluído. Vale também para as sessões de pacote.
- **Lotes:** produtos com controle de validade pedem a data em cada entrada. O consumo usa primeiro o lote que vence antes. Um lote vencido não é usado e fica no saldo até a baixa como perda.
- **Falta de saldo:** não impede a conclusão, porque o serviço já foi feito. O saldo fica negativo e aparece como aviso. A entrada seguinte cobre a diferença antes de encher o lote.
- **Inventário:** a pessoa digita o que contou. A contagem é recusada se o saldo mudou desde que a tela abriu. O que foi contado sem diferença também fica no histórico.
- **Desfazer:** só uma entrada, e só enquanto os produtos dela não tiverem outra movimentação. Depois disso, o custo médio já foi usado em outras contas.
- **Módulos:** `stock` escuta `AppointmentCompleted` e consulta os fornecedores de `finance` por `SupplierDirectory`. Nenhum módulo depende de `stock`.
- **Acesso:** `stock:manage`, para administrador e gerente. Só quem controla todas as unidades muda o que os serviços usam.

## Consequências

A compra e a conta a pagar são registradas separadamente. O consumo não entra como custo nos indicadores, que já contam as despesas com produtos pela conta a pagar.

Não há venda de produtos para clientes, transferência entre unidades nem pedido de compra. Uma transferência pode ser registrada como uso interno em uma unidade e entrada na outra.

Um custo digitado errado só pode ser corrigido enquanto a entrada puder ser desfeita.
