# 29. Agendamento pelo próprio cliente

Data: 2026-12-28. Situação: aceita. Complementa os ADRs 11, 15 e 27.

## Decisão

- **Pedido, e não marcação:** o que o cliente marca fica pendente até a recepção confirmar. O horário já ocupa a agenda, com as mesmas regras e a mesma trava usadas pela recepção (`AppointmentWriter`).
- **`requested_at`:** separa o pedido que espera resposta do agendamento pendente que a própria recepção criou. Qualquer mudança de situação o apaga.
- **Remarcar é pedir de novo:** o horário anterior é liberado e o novo espera confirmação, mesmo que o anterior estivesse confirmado. Trocar serviços ou unidade exige cancelar e pedir outro.
- **Prazo do sinal:** o cliente cancela e remarca sozinho até a antecedência definida na regra do sinal. Com sinal pago, vale a regra do dia em que ele foi recebido. Assim o aplicativo nunca aceita um cancelamento que faça o cliente perder o sinal.
- **`ChangeDeadlines`:** a agenda declara a pergunta sobre o prazo, e o módulo de vendas responde. Vendas já depende da agenda, e o contrário criaria um ciclo.
- **Limites:** cada unidade liga ou desliga a marcação e define a antecedência mínima (2 horas no início) e quantos dias a agenda fica aberta (60 no início). Cada pessoa tem no máximo 3 pedidos sem resposta, para que ninguém ocupe a agenda sozinho.
- **Serviço fora do aplicativo:** cada serviço pode ser marcado só pela recepção. Ele não aparece para o cliente, nem o preço.
- **Área própria:** o cliente usa só `/me`. As respostas não trazem observações da equipe, salas, códigos de pagamento nem motivos de desconto. O motivo de um cancelamento aparece para o cliente, e a tela da recepção avisa isso. O agendamento de outra pessoa responde "não encontrado".
- **Avisos:** o pedido tem um texto próprio, que não diz que o horário está marcado. Não há lembrete de um horário que ainda não foi confirmado.

## Consequências

A recepção precisa acompanhar os pedidos. A agenda mostra quantos esperam resposta, e a lista atualiza a cada minuto.

Um pedido que passa do horário sem resposta continua pendente e deixa de contar no limite do cliente.

O texto novo do WhatsApp precisa da aprovação da Meta. Até lá, esse aviso sai por e-mail.
