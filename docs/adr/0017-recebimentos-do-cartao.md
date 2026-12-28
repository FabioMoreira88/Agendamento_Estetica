# 17. Taxas e recebimentos do cartão

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Taxas por unidade:** cada unidade guarda a taxa e o prazo de débito, link de pagamento e crédito em 1 a 12 vezes. Uma opção diz se as vendas parceladas caem uma parcela por mês ou de uma vez.
- **Uma parcela a receber para cada depósito previsto:** o módulo `finance` as gera na mesma transação do pagamento ou do sinal, a partir do evento `MoneyMoved`. A taxa do dia é copiada. Mudar o contrato vale só para as próximas vendas.
- **Taxa não cadastrada não impede a venda:** a parcela é gerada sem taxa, com aviso na tela. O prazo usado é de 1 dia no débito e 30 nos demais.
- **Estorno:** reduz as parcelas que ainda não caíram, na proporção de cada uma. O que já caiu vira um desconto a fazer nos próximos depósitos, com a taxa devolvida na mesma proporção.
- **Conferência com o extrato:** a pessoa escolhe as parcelas de um depósito e informa o dia e o valor do extrato. Um valor diferente do esperado exige motivo. A conferência pode ser desfeita, com motivo, e o registro continua na lista.
- **Nada se apaga:** o banco recusa mudar a venda, a taxa e as parcelas conferidas.
- **Acesso:** administrador e gerente, com a permissão `card:manage`.

## Consequências

A conta do cliente fica quitada na hora do pagamento, e não quando a operadora deposita. O fluxo de caixa usará o dia do depósito.

A previsão passa o fim de semana para a segunda-feira, mas não conhece os feriados. A taxa é um percentual. Tarifa fixa por venda e aluguel da maquininha aparecem como diferença na conferência. Algumas operadoras não devolvem a taxa no estorno, o que também aparece como diferença.

As vendas no cartão anteriores a esta versão ganham parcelas sem taxa, já descontado o que foi estornado. O extrato é conferido à mão. A importação de arquivos da operadora pode vir com as integrações da Fase 6.
