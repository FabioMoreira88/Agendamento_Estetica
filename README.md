# Agendamento Estética

Plataforma de gestão para estabelecimentos de estética: agenda, clientes, profissionais, pagamentos, financeiro, comissões, pacotes, estoque e relatórios.

O projeto está na Fase 1 (fundação). Hoje existem a base da API, a base do sistema web e o ambiente em Docker. Ainda não há login nem telas de gestão.

## Estrutura

| Pasta | Conteúdo |
| --- | --- |
| `backend/` | API em Java 21 e Spring Boot, com as migrations do Flyway |
| `apps/web/` | Sistema web em Next.js |
| `infra/` | Configuração do Nginx |
| `docs/adr/` | Decisões de arquitetura |

## Rodar o sistema completo

Requer Docker.

1. Copie `.env.example` para `.env` e defina as duas senhas.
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

## Verificar

```sh
cd backend && ./gradlew build        # compila e testa; usa contêineres de teste
pnpm lint && pnpm typecheck && pnpm build
```

O GitHub Actions executa as mesmas verificações em cada pull request e também sobe o sistema completo no Docker.
