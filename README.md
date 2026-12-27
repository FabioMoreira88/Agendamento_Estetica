# Agendamento Estética

Plataforma de gestão para estabelecimentos de estética: agenda, clientes, profissionais, pagamentos, financeiro, comissões, pacotes, estoque e relatórios.

O projeto está na Fase 1 (fundação). A API já tem login, usuários, perfis e permissões por unidade, unidades e auditoria. O sistema web ainda só mostra se a API está funcionando.

## Estrutura

| Pasta | Conteúdo |
| --- | --- |
| `backend/` | API em Java 21 e Spring Boot, com as migrations do Flyway |
| `apps/web/` | Sistema web em Next.js |
| `packages/api-client/` | Contrato OpenAPI e cliente TypeScript gerado dele |
| `infra/` | Configuração do Nginx |
| `docs/adr/` | Decisões de arquitetura |

## Rodar o sistema completo

Requer Docker.

1. Copie `.env.example` para `.env` e preencha os campos vazios. `ADMIN_EMAIL` e `ADMIN_PASSWORD` criam o primeiro administrador.
2. Execute `docker compose --profile app up --build`.
3. Abra http://localhost:8000.

## Desenvolver

Requer Java 21, Node.js 24 e Docker. O pnpm é ativado com `corepack enable`.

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
pnpm lint && pnpm typecheck && pnpm build
```

O GitHub Actions executa as mesmas verificações em cada pull request e também sobe o sistema completo no Docker.
