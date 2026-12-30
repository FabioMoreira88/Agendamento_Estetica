# 22. Pacotes de sessões

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Modelo e venda separados:** `package_template` é o que uma unidade oferece. `client_package` guarda uma cópia do dia da venda, então mudar o modelo não muda o que já foi vendido.
- **Mesma conta dos atendimentos:** a venda abre uma `sale` ligada ao pacote, e não a um atendimento. Pagamentos, parcelas do cartão, descontos, estornos e valores a receber funcionam como nas demais contas.
- **Uso na chegada:** o serviço coberto usa uma sessão do pacote que vence primeiro e não entra na conta do dia. Um atendimento todo coberto não tem conta, e o sinal dele vira crédito. Falta e cancelamento do horário não gastam sessão.
- **Validade:** conta o dia marcado do atendimento. Um pacote vencido para de cobrir, e a gerência pode prorrogar com um motivo.
- **Por unidade:** desde 2026-12-30, a pedido do dono do produto, cada unidade cadastra e vende os seus pacotes, e o nome só não se repete dentro dela. Também por escolha dele, o pacote vendido só cobre atendimentos na unidade que vendeu, que recebe o dinheiro e decide prorrogação e cancelamento. Na mudança, cada unidade ficou com uma cópia dos modelos que já existiam.
- **Valor da sessão:** preço do serviço no pacote, já com desconto, dividido pelas sessões. As frações de centavo se acumulam, para que a soma dê exatamente o preço.
- **Cancelamento:** escolha do dono do produto. O cliente paga só as sessões usadas, pelo valor do pacote e sem multa. O que passou disso vira crédito, que a gerência pode devolver em dinheiro.
- **Comissão:** escolha do dono do produto. É gerada a cada sessão concluída, sobre o valor da sessão. A do parceiro é devida na proporção do que o cliente pagou do pacote.
- **Indicadores:** a receita entra no mês de cada sessão usada, junto com a comissão dela. No fluxo de caixa, entra quando o cliente paga.
- **Módulos:** `packages` depende de `sales`. Para saber o que não cobrar, `sales` consulta a interface `SessionCoverage`, que `packages` implementa. `commission` e `finance` leem as sessões por `PackageSessions` e `PackageLedger`.
- **Travas:** a conta do pacote é travada antes de o pacote ser lido. Duas chegadas não usam a mesma sessão, e um cancelamento não cruza com um pagamento.
- **Acesso:** `package:sell` vende e consulta, para administrador, gerente e recepção. `package:manage` cadastra modelos, prorroga e cancela, para administrador e gerente, cada um nas suas unidades.

## Consequências

O cliente que compra na recepção precisa ter a venda registrada antes da chegada para usar a primeira sessão no mesmo dia. Uma conta já aberta não muda para o pacote.

O valor de um pacote vencido e não prorrogado não entra nos indicadores, porque o cliente ainda pode pedir a devolução.

Não há cobrança com datas combinadas, como carnê. O cliente pode pagar em partes, e o que falta aparece como valor a receber sem vencimento.

As regras de validade e cancelamento devem constar no contrato entregue ao cliente e passar por um advogado.
