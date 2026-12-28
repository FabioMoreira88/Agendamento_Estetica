# Aplicativo de celular

O aplicativo fica em `apps/mobile` e usa a mesma API do sistema web. Ele não sobe com o Docker: roda no celular e conversa com o sistema que já está no ar.

## Abrir no seu celular

O celular e o computador precisam estar na mesma rede Wi-Fi.

1. No `.env`, defina `BIND_ADDRESS=0.0.0.0`, para o celular alcançar o sistema. Só faça isso em uma rede de confiança.
2. Para receber os códigos de criação de conta, preencha os campos `SMTP_` do `.env`. Sem um serviço de e-mail, use a caixa de teste explicada no `.env.example`.
3. Suba o sistema com `docker compose --profile app up --build`. Com a caixa de teste, use `docker compose --profile app --profile mail up --build` e leia as mensagens em http://localhost:8025.
4. Instale no celular o Expo Go para o SDK 58, em https://expo.dev/go.
5. Em outro terminal, na raiz do projeto:

   ```sh
   corepack enable
   pnpm install
   pnpm dev:mobile
   ```

6. Leia o QR code que aparece no terminal: no Android, pelo Expo Go. No iPhone, pela câmera.

Se o aplicativo abrir e não falar com o servidor, confira se `http://IP-DO-COMPUTADOR:8000` abre no navegador do celular. No Windows, libere a porta 8000 no firewall para redes privadas.

Para usar outro endereço, crie `apps/mobile/.env` com `EXPO_PUBLIC_API_URL=https://endereco-do-sistema`.

## O que o cliente faz

- Cria a conta com um código que chega por e-mail, entra e recupera a senha.
- Vê serviços, preços e horários livres, e pede um horário. A recepção confirma.
- Remarca e cancela até o prazo do sinal.
- Acompanha os próximos horários, o histórico, os pacotes, os sinais, o crédito e as contas.
- Muda os próprios dados, a senha, os termos aceitos e os avisos pelo WhatsApp, e exclui a conta.

Os pagamentos continuam na recepção até a integração com um meio de pagamento, na Fase 6.

## O que o profissional faz

O aplicativo mostra esta área a quem tem o usuário ligado a um cadastro de profissional ativo. A ligação é feita no sistema web, em Profissionais.

- Vê a própria agenda por dia, com os bloqueios e os fechamentos da unidade.
- Inicia e conclui os atendimentos e lê as observações e preferências do cliente.
- Procura os clientes que atende, vê o histórico com ele e abre ou preenche a ficha de saúde.
- Consulta as próprias comissões e as que já foram pagas.
- Bloqueia a própria agenda, se o perfil tiver a permissão "Bloquear a própria agenda". Ela começa desligada. Ligue no sistema web, em Perfis.

O telefone do cliente não aparece para o profissional, como no sistema web.

## Publicar nas lojas

Ainda não foi feito. Vai precisar de:

- O sistema em um endereço `https://`, informado em `EXPO_PUBLIC_API_URL` ao gerar o aplicativo.
- Contas de desenvolvedor na Apple e no Google.
- Nome definitivo em `APP_NAME`, ícone em `apps/mobile/assets` e o identificador `br.com.agendamentoestetica.app`, em `apps/mobile/app.config.ts`. O identificador não muda depois da primeira publicação.
- Política de privacidade em um endereço público.
