# 1. Monólito modular no backend

Data: 2026-12-27. Situação: aceita.

## Contexto

A plataforma terá muitos módulos que compartilham transações (agenda, pagamentos, comissões, caixa). Microserviços foram descartados para este momento na especificação.

## Decisão

Um único serviço Spring Boot, com um pacote por módulo abaixo de `com.agendamentoestetica`. O que está na raiz do pacote é a interface pública do módulo. Os subpacotes só podem ser usados por ele e seguem as camadas descritas no [ADR 18](0018-pacotes-por-camada.md).

O Spring Modulith verifica essa regra em `ModularityTests`, e o build falha quando ela é violada.

## Consequências

Uma operação que envolve vários módulos usa uma só transação no banco. Um módulo pode virar serviço separado no futuro, porque os limites já estão explícitos.
