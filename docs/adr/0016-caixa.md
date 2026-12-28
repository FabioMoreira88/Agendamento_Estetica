# 16. Caixa

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Um caixa por unidade:** abre com o troco inicial e pode atravessar mais de um dia. O banco impede dois caixas abertos na mesma unidade.
- **Dinheiro exige caixa aberto:** vale para pagamento, sinal, estorno e devolução de crédito. As outras formas são aceitas com o caixa fechado, porque não passam pela gaveta.
- **Contagem antes do esperado:** com o caixa aberto, a API não informa o valor esperado nem as vendas. Quem fecha informa o que contou e só então vê a diferença. A contagem não pode ser refeita.
- **Diferença justificada:** o caixa fecha mesmo com diferença, mas o próximo só abre depois da justificativa, que é dada uma única vez.
- **Sangria e suprimento:** exigem motivo e não podem ser desfeitos. Um erro se corrige com o lançamento contrário.
- **A gaveta não fica negativa:** uma saída maior que o dinheiro do caixa é recusada.
- **Todo dinheiro em um só lugar:** a tabela `money_movement` guarda cada entrada e saída de todas as formas de pagamento, com ou sem caixa. O fechamento por forma de pagamento e, depois, o fluxo de caixa partem dela. O que foi registrado antes do caixa foi copiado na migração.
- **Entre módulos:** o módulo novo `finance` escuta o evento `MoneyMoved`, que `sales` publica na mesma transação. Se o caixa recusa, o pagamento também é desfeito.
- **Ao mesmo tempo:** movimentar e fechar travam o caixa no banco. Um pagamento que chega durante o fechamento entra na conta ou é recusado.
- **Acesso:** administrador, gerente e recepcionista operam o caixa, com a permissão `cash:operate`.

## Consequências

A recusa de uma saída maior que o saldo permite descobrir, por tentativa, quanto há no caixa. Cada pagamento também continua visível na conta do cliente. A contagem às cegas evita o ajuste distraído, mas não impede quem queira somar as contas do dia. As sangrias ficam na auditoria com o nome de quem fez.

O que não é dinheiro e foi recebido com o caixa fechado não aparece em nenhum fechamento. Vai aparecer no fluxo de caixa.
