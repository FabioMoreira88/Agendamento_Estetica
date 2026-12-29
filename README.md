# Agendamento Estética

Plataforma de gestão para estabelecimentos de estética: agenda, clientes, profissionais, pagamentos, financeiro, comissões, pacotes, estoque e relatórios.

O projeto está na Fase 5 (aplicativo e avisos). A API e o sistema web já têm login, usuários, perfis e permissões por unidade, unidades, auditoria, clientes, consentimentos, serviços, salas, equipamentos, profissionais, horários de trabalho, bloqueios, agendamentos, calendário, lista de espera, ficha de saúde, contas dos atendimentos, pagamentos, estornos, sinal, crédito do cliente, caixa, recebimentos do cartão, comissões, contas a pagar, fluxo de caixa, indicadores, pacotes de sessões, estoque, relatórios em Excel e PDF, painel gerencial, metas dos profissionais, avisos aos clientes pelo aplicativo, por WhatsApp e por e-mail e o agendamento feito pelo próprio cliente. O aplicativo de celular tem a área do cliente e a do profissional.

## Estrutura

| Pasta | Conteúdo |
| --- | --- |
| `backend/` | API em Java 21 e Spring Boot, com as migrations do Flyway |
| `apps/web/` | Sistema web em Next.js |
| `apps/mobile/` | Aplicativo de celular em Expo e React Native |
| `packages/api-client/` | Contrato OpenAPI e cliente TypeScript gerado dele |
| `packages/illustrations/` | Ilustrações usadas na web e no aplicativo |
| `packages/masks/` | Máscaras de telefone, CPF, CNPJ e CEP da web e do aplicativo |
| `infra/` | Configuração do Nginx |
| `docs/adr/` | Decisões de arquitetura |

## Rodar o sistema completo

Requer Docker.

1. Copie `.env.example` para `.env` e preencha os campos vazios. `ADMIN_EMAIL` e `ADMIN_PASSWORD` criam o primeiro administrador.
2. Execute `docker compose --profile app up --build`.
3. Abra http://localhost:8000 e entre com esse administrador.

Para enviar os avisos por e-mail, preencha os campos `SMTP_` do `.env` e ligue o envio de cada unidade em Avisos, Configurar avisos. Os mesmos campos são necessários para o cliente criar conta e recuperar a senha, porque o código chega por e-mail. `APP_NAME` é o nome que assina esses e-mails.

Para enviar também pelo WhatsApp, siga [docs/whatsapp.md](docs/whatsapp.md). Para enviar pelo aplicativo, siga "Avisos no celular" em [docs/aplicativo.md](docs/aplicativo.md).

## Abrir o aplicativo no celular

Com o sistema no ar, execute `pnpm install` e `pnpm dev:mobile` e leia o QR code com o celular. A preparação está em [docs/aplicativo.md](docs/aplicativo.md).

## Desenvolver

Requer Java 21, Node.js 24 e Docker. O pnpm é ativado com `corepack enable`, que o Node.js 26 não traz mais.

```sh
docker compose up -d                 # só PostgreSQL e Redis

cd backend                           # API em http://localhost:8080
set -a; . ../.env; set +a
./gradlew bootRun

pnpm install                         # em outro terminal, na raiz
pnpm dev:web                         # web em http://localhost:3000
```

## Documentação da API

Com `API_DOCS_ENABLED=true` no `.env`, o Swagger fica em `/api/docs`.

Ao mudar um endpoint, execute `./gradlew updateOpenApi` em `backend/` e inclua `packages/api-client/openapi.json` no commit. Um teste falha quando o arquivo está desatualizado.

## Verificar

```sh
cd backend && ./gradlew build        # compila e testa; usa contêineres de teste
pnpm lint && pnpm typecheck && pnpm test && pnpm build
```

Os testes no navegador usam o sistema completo já no ar, com as permissões padrão dos perfis, e criam registros a cada execução. Rode em um banco de teste:

```sh
pnpm --filter web exec playwright install chromium
set -a; . ./.env; set +a
pnpm --filter web e2e
pnpm --filter mobile e2e             # precisa da caixa de e-mail de teste, com --profile mail
```

O GitHub Actions executa as mesmas verificações em cada pull request e também sobe o sistema completo no Docker.
