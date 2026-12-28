# 14. Contas, pagamentos e estornos

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Uma conta por atendimento:** o módulo `sales` abre a conta quando a chegada do cliente é registrada. A agenda publica o evento `ClientArrived`, e a conta é gravada na mesma transação. Assim, nenhum atendimento fica sem cobrança. A partir da chegada os serviços não mudam mais, então o total só varia com descontos.
- **Total e pago separados:** a conta guarda o total com desconto e o valor pago sem os estornos. O que falta pagar é a diferença. O banco recusa um valor pago maior que o total.
- **Vários pagamentos:** cada forma de pagamento é um registro. Só o cartão de crédito é parcelado, em até 12 vezes.
- **Desconto por serviço:** exige motivo e não pode deixar o total abaixo do que já foi pago. É por serviço porque a comissão será calculada sobre o preço com desconto.
- **Nada se apaga:** o banco recusa alterar ou excluir pagamentos e estornos e excluir contas. Um erro se corrige com um estorno, inteiro ou em parte, que exige motivo. O valor estornado volta a ficar em aberto. Se o cliente não deve mais, a gerência dá o desconto correspondente.
- **Sem registro em dobro:** quem envia gera um código para cada pedido. Repetir o mesmo pedido devolve a conta sem lançar de novo, e usar o código com outros valores é recusado.
- **Pagamentos ao mesmo tempo:** quem altera valores trava a conta no banco, então a soma nunca passa do total.
- **Cartão:** o sistema guarda só o código do comprovante, que é opcional, e recusa o que parece um número de cartão.
- **Acesso:** a recepção vê contas e registra pagamentos. Desconto e estorno são da gerência. O profissional não vê contas.
- **Auditoria:** guarda valores e forma de pagamento, mas não os motivos, que podem falar da pessoa.

## Consequências

As formas de pagamento são registradas à mão. A cobrança por um provedor entra na Fase 6 e criará os mesmos registros de pagamento. O recibo não substitui a nota fiscal e ainda não traz CNPJ, porque o sistema não tem esse cadastro. Sinal, caixa, taxas de cartão e comissões são os próximos passos desta fase. Um serviço extra decidido durante o atendimento precisa de outro agendamento.
