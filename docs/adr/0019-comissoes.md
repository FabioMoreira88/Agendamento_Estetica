# 19. Comissões

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Vínculo no cadastro do profissional:** empregado ou parceiro. Ele é copiado para a comissão, e mudar o cadastro vale só para os próximos atendimentos.
- **Uma comissão por serviço concluído:** o módulo `commission` a gera na mesma transação da conclusão, a partir do evento `AppointmentCompleted`.
- **Quando é devida:** a do empregado, inteira na conclusão, mesmo que o cliente não pague. A do parceiro, na proporção do que o cliente pagou da conta.
- **Base:** o preço com desconto, sem descontar a taxa do cartão. Um desconto dado depois da conclusão muda a comissão enquanto ela não foi paga ao empregado. O que ele já recebeu não volta.
- **Estorno:** reduz a comissão do parceiro. Se ela já foi paga, a diferença é descontada do próximo pagamento.
- **Prioridade das regras:** campanha, profissional com serviço, profissional, serviço e categoria. Entre campanhas vence a mais específica. No empate, a da unidade e depois a mais nova. A regra do serviço continua no cadastro dele.
- **Dia da regra:** o dia em que o atendimento estava marcado, no fuso da unidade.
- **Regra copiada:** a comissão guarda uma cópia. Mudar ou apagar uma regra não altera o que já foi gerado.
- **Serviço sem regra:** a comissão nasce zerada e aparece com aviso. Depois de cadastrar a regra, um botão a aplica só a quem ficou sem.
- **Pagamento:** junta tudo o que um profissional tem a receber em uma unidade até um dia. É recusado se o total mudou desde que a tela foi aberta. Pode ser desfeito, com motivo, e o registro continua na lista.
- **Acesso:** `commission:manage` para administrador e gerente. `commission:own` para o profissional ver só as suas. Uma regra geral exige a permissão em todas as unidades.

## Consequências

O sistema registra o pagamento, mas não transfere dinheiro. Se o valor sair do caixa, é preciso registrar uma sangria.

Os profissionais já cadastrados entram como empregados e precisam ser conferidos. Atendimentos concluídos antes desta versão não geram comissão.

Encargos, descanso semanal remunerado e retenção de impostos não são calculados. As regras de vínculo precisam da conferência de contador ou advogado.
