# 37. Menu em cinco divisões

Data: 2026-12-29. Situação: aceita.

## Contexto

O menu tinha 26 itens em uma lista só, e quem administra precisava rolar para achar uma página.

## Decisão

- **Cinco divisões por assunto:** Atendimento, Financeiro, Resultados, Serviços e equipe, e Administração. Uma página nova entra em uma delas, em `navigation.ts`.
- **No computador, uma barra de ícones:** cada divisão abre um painel com as suas páginas. Sobra mais espaço para a agenda e as tabelas, e em troca toda página pede dois cliques.
- **No celular, uma barra embaixo:** Início, Agenda, Clientes, Contas e Menu, que traz o resto.
- **Página inicial:** mostra as mesmas divisões abertas, com a ilustração de cada uma.
- **Permissões:** cada pessoa só vê as páginas que pode abrir, e uma divisão vazia some.
- **Ilustrações próprias:** ficam em `packages/illustrations`, em SVG, e a web e o aplicativo usam o mesmo desenho. Cada um passa as suas cores, então o tema escuro não precisa de outro arquivo.

## Consequências

O aplicativo ganha o módulo `react-native-svg`. Quem já instalou uma versão compilada do aplicativo precisa de uma nova.
