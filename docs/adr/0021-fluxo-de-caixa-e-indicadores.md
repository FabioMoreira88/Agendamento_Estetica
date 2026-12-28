# 21. Fluxo de caixa e indicadores

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Sem lançamento próprio:** os dois são calculados na consulta, a partir do que cada módulo já registrou. Não há como divergirem da origem.
- **Fluxo de caixa pelo dia do dinheiro:** dinheiro, Pix e transferência contam no dia em que foram recebidos. O cartão conta no dia do depósito conferido, pelo valor depositado. Despesas e comissões contam no dia do pagamento. Suprimentos e sangrias ficam de fora, porque só mudam o dinheiro de lugar.
- **Previsão:** soma os depósitos do cartão ainda não conferidos e as contas em aberto, no dia do vencimento. O que está atrasado conta em hoje.
- **Sem data prevista:** o que os clientes devem e as comissões a pagar aparecem à parte, fora do saldo previsto.
- **Saldo inicial:** informado por unidade, com o dia em que valia. O saldo dos outros dias é calculado para a frente e para trás. Se faltar o de uma unidade ativa, o fluxo mostra só o acumulado do período.
- **Indicadores pelo mês do que foi feito:** a conta aberta na chegada do cliente entra no mês da chegada, mesmo sem pagamento. O sinal retido entra no mês em que foi retido, a comissão no mês do serviço e a despesa no mês informado nela.

As contas dos indicadores são:

| Indicador | Conta |
| --- | --- |
| Faturamento bruto | preço cheio dos serviços + sinais retidos |
| Receita líquida | faturamento bruto − descontos |
| Margem de contribuição | receita líquida − taxas do cartão − comissões − despesas variáveis |
| Lucro operacional estimado | margem de contribuição − despesas fixas |

- **Taxas do cartão:** as das vendas do mês, mais a diferença entre o esperado e o depositado pela operadora.
- **Módulos:** `finance` consulta `sales` e `commission` pelas interfaces `SalesLedger` e `CommissionLedger`.
- **Acesso:** `cash-flow:manage`, para administrador e gerente, cada um nas suas unidades.

## Consequências

O lucro é uma estimativa. Impostos e salários só entram se forem registrados como despesa. O custo estimado no cadastro do serviço não entra, porque os produtos já contam como despesa variável.

Um estorno não reduz a receita: a conta volta a ficar em aberto. Para reduzir a receita, é preciso dar desconto na conta.

As consultas somam os registros a cada abertura da tela. Se ficarem lentas com muitos anos de dados, será preciso guardar totais por mês.
