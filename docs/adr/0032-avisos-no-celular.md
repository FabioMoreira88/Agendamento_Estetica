# 32. Avisos no celular

Data: 2026-12-28. Situação: aceita. Complementa os ADRs 26, 28 e 30.

## Decisão

- **Aplicativo primeiro:** o aviso sai pelo aplicativo quando o cliente o ativou no celular. O WhatsApp e o e-mail entram, nesta ordem, só quando ele falha ou não está ativado. Assim ninguém recebe o mesmo aviso duas vezes, e a empresa paga menos mensagens.
- **Expo como caminho:** o servidor fala com um serviço só, que repassa à Apple e ao Google. O serviço é gratuito e não promete disponibilidade, e por isso os outros canais continuam de reserva. O módulo `push` esconde o Expo do resto do sistema.
- **`EXPO_ACCESS_TOKEN` obrigatório:** sem ele, o canal não pode ser ligado. Com a segurança reforçada ligada na conta do Expo, quem descobrir o endereço de um celular não consegue mandar avisos a ele.
- **Aceito não é entregue:** o Expo responde na hora com uma senha, e só depois conta se a Apple ou o Google aceitaram. O servidor pergunta a partir de 15 minutos. Se nenhum celular aceitou, o próximo canal assume, desde que o aviso ainda valha.
- **Um celular por sessão:** o registro vale enquanto a pessoa não sai da conta. Trocar a senha, desativar o usuário ou excluir a conta também encerram os avisos. A sessão que só venceu continua recebendo, porque ficar uma semana sem abrir o aplicativo não é sair dele.
- **Celular que mudou de dono:** o registro mais recente vale, e a conta anterior deixa de avisar naquele celular.
- **A permissão do celular manda:** o aplicativo não tem um botão próprio para desligar. Ele lê a permissão a cada abertura e acerta o registro no servidor.
- **Texto sem o procedimento:** é o mesmo dos outros canais. O texto passa pelo Expo, pela Apple e pelo Google e aparece na tela bloqueada. Junto vão só o tipo do aviso e o identificador do assunto, para o toque abrir a tela certa.
- **Só para clientes:** o profissional ainda não recebe avisos.

## Consequências

Se a pessoa desligar as notificações nos ajustes e não abrir mais o aplicativo, o servidor não fica sabendo. O aviso consta como enviado, e os outros canais não entram.

O histórico diz quando o aviso foi aceito, e não quando foi visto. Só o WhatsApp informa que chegou.

O Expo Go não recebe estes avisos. Para testar, é preciso gerar o aplicativo.
