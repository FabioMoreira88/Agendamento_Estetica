# 35. Permissões do perfil Cliente

Data: 2026-12-29. Situação: aceita. Altera o ADR 0027.

## Contexto

O perfil Cliente era fixo e sem permissões. O administrador quer poder dar permissões a qualquer perfil.

## Decisão

- O perfil Cliente passa a ser editável em Perfis e permissões. Começa sem nenhuma permissão, como antes.
- Uma permissão marcada vale para todos os clientes, em todas as unidades.
- Alterar as permissões dos perfis continua exclusivo do administrador.
- O cliente usa essas funções no sistema web, com o mesmo login. O aplicativo continua mostrando só a área do cliente.

Foi considerado dar permissões a uma pessoa por vez. O responsável pelo projeto preferiu liberar o perfil.

## Consequências

Qualquer pessoa cria uma conta de cliente pelo aplicativo. Uma permissão que mostra ou altera dados de outras pessoas, marcada neste perfil, fica ao alcance de desconhecidos. A tela avisa sobre isso.
