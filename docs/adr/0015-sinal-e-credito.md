# 15. Sinal e crédito do cliente

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Sinal ligado ao agendamento:** é recebido antes da chegada, em uma ou mais vezes, e a soma não passa do total do atendimento. Quando o cliente chega, o sinal entra na conta como pagamento. O que passar do total vira crédito.
- **O destino depende da antecedência:** quem cancela dentro do prazo recebe o valor como crédito. Quem cancela depois do prazo ou falta perde o sinal. Se o cancelamento é do estabelecimento, o valor sempre vira crédito. Por isso, cancelar exige informar quem cancelou.
- **Prazo por unidade:** começa em 24 horas e pode ir de 0 a 720. O prazo é copiado no sinal quando ele é recebido, então mudar a regra não afeta o que já foi combinado com o cliente.
- **Exceção:** a gerência pode transformar em crédito um sinal guardado ou retido, com motivo.
- **Crédito é um extrato:** o saldo é a soma dos lançamentos, que o banco não deixa alterar nem excluir. Ele vale em todas as unidades. A devolução em dinheiro é da gerência, exige motivo e registra a unidade de onde o dinheiro saiu.
- **Estorno de sinal ou crédito:** o valor volta para o crédito do cliente, e não para o meio de pagamento original. Se o cliente quiser o dinheiro, a gerência devolve o crédito.
- **Ao mesmo tempo:** gastos e devoluções do mesmo cliente são feitos um de cada vez, então o saldo nunca fica negativo.
- **Entre módulos:** a agenda publica o evento `AppointmentReleased` no cancelamento e na falta. O módulo `sales` decide o destino do sinal na mesma transação.

## Consequências

O estabelecimento precisa informar a regra ao cliente antes de receber, e a tela mostra o texto. O sistema não guarda a prova desse aviso. As regras de retenção devem ser conferidas com um advogado, por causa do Código de Defesa do Consumidor.

Remarcar mantém o sinal, e o prazo passa a contar do novo horário. Um cliente pode, então, remarcar em cima da hora e cancelar depois sem perder o valor. A recepção vê o histórico de remarcações e pode recusar. O crédito não tem validade. O sinal retido ainda não aparece em um relatório de receitas, que vem com o fluxo de caixa.
