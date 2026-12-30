# Aplicativo de celular

O aplicativo fica em `apps/mobile` e usa a mesma API do sistema web. Ele não sobe com o Docker: roda no celular e conversa com o sistema que já está no ar.

## Abrir no seu celular

O celular e o computador precisam estar na mesma rede Wi-Fi.

1. No `.env`, defina `BIND_ADDRESS=0.0.0.0`, para o celular alcançar o sistema. Só faça isso em uma rede de confiança.
2. Para receber os códigos de criação de conta, preencha os campos `SMTP_` do `.env`. Sem um serviço de e-mail, use a caixa de teste explicada no `.env.example`.
3. Suba o sistema com `docker compose --profile app up --build`. Com a caixa de teste, use `docker compose --profile app --profile mail up --build` e leia as mensagens em http://localhost:8025.
4. Instale no celular o Expo Go para o SDK 58, em https://expo.dev/go.
   No iPhone, o Expo Go exige a mesma conta gratuita do Expo no aplicativo e no computador. Crie em https://expo.dev/signup, entre no aplicativo e, em `apps/mobile`, execute `pnpm exec expo login`, depois do `pnpm install` do passo 5.
5. Em outro terminal, na raiz do projeto:

   ```sh
   corepack enable
   pnpm install
   pnpm dev:mobile
   ```

6. Leia o QR code que aparece no terminal: no Android, pelo Expo Go. No iPhone, pela câmera.

Se aparecer `Cannot find module ... pnpm.cjs`, o Node é antigo e não conhece o pnpm 12. Instale o Node 24 atual, apague a pasta `corepack` que fica em `%LOCALAPPDATA%\node` no Windows, ou em `~/.cache/node` no Linux e no macOS, e repita o passo 5.

Se o aplicativo abrir e não falar com o servidor, confira se `http://IP-DO-COMPUTADOR:8000` abre no navegador do celular. No Windows, libere a porta 8000 no firewall para redes privadas.

Para usar outro endereço, crie `apps/mobile/.env` com `EXPO_PUBLIC_API_URL=https://endereco-do-sistema`.

## A imagem da unidade

A imagem enviada no sistema web, em Unidades ou em Imagens, aparece no topo das telas principais e esmaecida no fundo, para o cliente e para o profissional. Prefira PNG com fundo transparente.

## O que o cliente faz

- Cria a conta com um código que chega por e-mail, entra e recupera a senha.
- Escolhe a unidade, que aparece com o endereço. A que ainda não recebe pedidos fica desativada, com o telefone da recepção.
- Vê serviços, preços e horários livres, e pede um horário. A recepção confirma.
- Remarca e cancela até o prazo do sinal.
- Acompanha os próximos horários, o histórico, os pacotes, os sinais, o crédito e as contas.
- Recebe os avisos no celular, e o toque abre o horário, os pagamentos ou os pacotes.
- Muda os próprios dados, a senha, os termos aceitos e os avisos pelo WhatsApp, e exclui a conta.

Os pagamentos continuam na recepção até a integração com um meio de pagamento, na Fase 6.

### Para uma unidade aparecer aberta

1. Em Agenda, Marcação pelo aplicativo, a unidade aceita pedidos.
2. Em Serviços, o serviço está marcado para o aplicativo. Um serviço novo já vem marcado.
3. Em Profissionais, alguém ativo atua na unidade, realiza o serviço e tem horário de trabalho nela.

## O que o profissional faz

O aplicativo mostra esta área a quem tem o usuário ligado a um cadastro de profissional ativo. A ligação é feita no sistema web, em Profissionais.

- Vê a própria agenda por dia, com os bloqueios e os fechamentos da unidade.
- Inicia e conclui os atendimentos e lê as observações e preferências do cliente.
- Procura os clientes que atende, vê o histórico com ele e abre ou preenche a ficha de saúde.
- Consulta as próprias comissões e as que já foram pagas. A aba some quando o estabelecimento não trabalha com comissão.
- Bloqueia a própria agenda, se o perfil tiver a permissão "Bloquear a própria agenda". Ela começa desligada. Ligue no sistema web, em Perfis.

O telefone do cliente não aparece para o profissional, como no sistema web.

## Avisos no celular

O cliente recebe pelo aplicativo quando ativa os avisos na tela inicial. O WhatsApp e o e-mail entram só quando o aplicativo falha ou não foi ativado.

O Expo Go não recebe estes avisos. É preciso gerar o aplicativo, e o sistema precisa estar em um endereço `https://`, porque o aplicativo gerado não aceita `http://`.

1. Crie uma conta gratuita em https://expo.dev. Em `apps/mobile`, execute `npx eas-cli@latest login` e depois `npx eas-cli@latest init`. Guarde o identificador do projeto que ele mostra.
2. **Android:** crie um projeto em https://console.firebase.google.com e, nele, um aplicativo Android com o identificador `br.com.agendamentoestetica.app`. Baixe o `google-services.json`.
3. Ainda no Firebase, em Configurações, Contas de serviço, gere uma chave privada. No site do Expo, abra o projeto, em Project settings, Credentials, Android, e envie a chave em FCM V1 service account key. Essa chave dá acesso ao envio: não a coloque no Git.
4. **iPhone:** precisa de uma conta paga de desenvolvedor da Apple. O Expo cria a chave dos avisos no primeiro `eas build`, se você aceitar.
5. No site do Expo, em Environment variables do projeto, crie para os ambientes `preview` e `production`:
   - `EXPO_PUBLIC_API_URL`: o endereço `https://` do sistema.
   - `EAS_PROJECT_ID`: o identificador do passo 1.
   - `GOOGLE_SERVICES_JSON`: do tipo arquivo, com o `google-services.json`.
6. Nas configurações da conta do Expo, crie um Access token e ligue Enhanced security for push notifications. Ponha o valor em `EXPO_ACCESS_TOKEN`, no `.env` do servidor, e suba o sistema de novo.
7. No sistema web, em Avisos, Configurar avisos, ligue "Enviar os avisos pelo aplicativo" em cada unidade.
8. Para testar no Android, execute `npx eas-cli@latest build --platform android --profile preview` e instale o arquivo pelo link que ele mostra. Entre com a conta de um cliente e toque em "Ativar avisos".

Depois de marcar um horário para esse cliente, o aviso chega em segundos. Em Avisos, o histórico mostra por onde ele saiu.

## Publicar nas lojas

Ainda não foi feito. Vai precisar de:

- O sistema em um endereço `https://`, informado em `EXPO_PUBLIC_API_URL` ao gerar o aplicativo.
- Contas de desenvolvedor na Apple e no Google.
- Nome definitivo em `APP_NAME`, ícone em `apps/mobile/assets` e o identificador `br.com.agendamentoestetica.app`, em `apps/mobile/app.config.ts`. O identificador não muda depois da primeira publicação.
- Política de privacidade em um endereço público.
