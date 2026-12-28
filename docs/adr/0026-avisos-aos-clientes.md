# 26. Avisos aos clientes

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Módulo `notifications`:** escuta os eventos de agenda, vendas e pacotes. Os outros módulos não sabem que ele existe.
- **Gravar primeiro, enviar depois:** o aviso é gravado na mesma transação do que o causou. Um agendamento desfeito não deixa aviso, e um serviço de e-mail fora do ar não impede agendar.
- **Sem repetição:** cada acontecimento tem uma chave única no banco. Antes de enviar, o servidor reserva o envio em uma transação própria, então duas instâncias nunca enviam o mesmo.
- **Queda durante o envio:** não dá para saber se a mensagem saiu. O envio é marcado como falho, e só uma pessoa pode repeti-lo.
- **Novas tentativas:** até quatro, depois de 1 minuto, 10 minutos, 1 hora e 4 horas. Um endereço recusado não é tentado de novo. Todas ficam no histórico, sem o endereço nem a resposta do servidor.
- **Aviso que perdeu o sentido:** remarcar ou cancelar descarta o que ainda não saiu sobre o mesmo horário. Depois da hora do atendimento, nada é enviado sobre ele.
- **Lembrete:** 24 horas antes, ou o que a unidade escolher. Se cair fora das 8h às 20h, é adiantado para as 20h anteriores. Quem marcou depois desse momento não recebe.
- **Pagamento pendente:** uma vez por conta, a partir do dia seguinte. O pacote é avisado 7 dias antes de vencer, e de novo se a validade mudar.
- **Texto sem o procedimento:** o aviso aparece na tela bloqueada, e o procedimento é dado sensível.
- **Canais:** `NotificationChannel` é a interface de cada meio de envio. O e-mail usa SMTP, aceito por qualquer serviço. Push e WhatsApp entram como novas implementações.
- **Desligado no começo:** o envio de cada unidade precisa ser ligado, para que ninguém receba mensagens sem o estabelecimento querer. Até lá, os avisos ficam só no histórico.
- **Acesso:** `notification:read` mostra o histórico, e `notification:manage` configura e reenvia.

## Consequências

Se a resposta do servidor de e-mail se perder na rede, a nova tentativa pode enviar a mesma mensagem outra vez. Ela leva o mesmo `Message-ID`, que muitos leitores usam para mostrar uma só.

O cliente ainda não escolhe quais avisos quer. Isso vem com a conta dele.
