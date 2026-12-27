# 2. Uma empresa com várias unidades

Data: 2026-12-27. Situação: aceita por Fabio.

## Contexto

A especificação pede várias unidades do mesmo estabelecimento. Atender várias empresas na mesma instalação exigiria separar os dados por empresa em todas as tabelas.

## Decisão

Cada instalação atende uma empresa. Toda tabela com dados de uma unidade tem `unit_id` obrigatório, e a API confere o acesso à unidade em cada chamada. O cadastro de clientes é único na empresa. Agenda e financeiro são separados por unidade.

## Consequências

O modelo e as consultas ficam mais simples. Vender a plataforma a outras empresas exige uma instalação por empresa ou uma migração do banco.
