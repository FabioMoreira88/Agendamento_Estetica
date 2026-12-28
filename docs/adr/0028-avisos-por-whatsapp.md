# 28. Avisos por WhatsApp

Data: 2026-12-28. Situação: aceita. Complementa o ADR 26.

## Decisão

- **API oficial da Meta, sem intermediário:** as ferramentas que imitam o WhatsApp Web violam os termos de uso, e o número pode ser bloqueado. Uma empresa parceira cobraria a mais e só é necessária para manter o mesmo número no celular.
- **Um aviso, um canal:** com os dois ligados, o aviso sai pelo WhatsApp. O e-mail fica de reserva e só entra quando o WhatsApp falha de vez ou o cliente não pode receber por ele.
- **Falha incerta não passa adiante:** se a resposta da Meta se perder, o cliente pode ter recebido. O envio é dado como falho, e só uma pessoa o repete.
- **Aceite do cliente:** a Meta exige o aceite antes da primeira mensagem. Ele fica no cadastro, começa desligado e entra na auditoria. Responder SAIR ou PARAR o retira na hora.
- **Textos aprovados:** `NotificationText` guarda cada texto uma vez, para o e-mail e para o WhatsApp. O aviso grava o texto e os valores, porque a Meta recebe os dois separados. Mudar um texto exige outro nome de modelo e outra aprovação.
- **Aprovação pelo sistema:** a tela de avisos envia os textos à Meta e mostra a situação de cada um, para ninguém copiá-los à mão.
- **Webhook:** a Meta avisa se a mensagem chegou. Cada chamada é conferida pela assinatura. Se ela chegar antes de o envio ser gravado, a resposta é 409, e a Meta repete.
- **Módulo `whatsapp`:** só conversa com a Meta e publica eventos. Não conhece avisos nem clientes.

## Consequências

Cada mensagem tem um custo, cobrado pela Meta direto da empresa.

Ninguém lê as respostas dos clientes nesse número. O sistema só entende o pedido para parar, e o resto é descartado sem ser guardado. O texto pede que o cliente fale com a unidade.

O Telegram ficou de fora: o cliente teria de iniciar a conversa antes de receber qualquer aviso. Ele entraria como mais um canal.
