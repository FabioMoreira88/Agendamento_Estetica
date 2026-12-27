# 6. Usuários, perfis e permissões por unidade

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Atribuição:** um usuário tem um ou mais perfis, cada um em uma unidade ou em todas. Administrador e Cliente valem sempre na empresa inteira.
- **Conferência:** uma permissão da empresa inteira vira a autorização `permissao`; em uma unidade, `permissao@unidade`. Um endpoint restrito a quem atua em toda a empresa usa `hasAuthority('permissao')`. Um endpoint que aceita permissão por unidade usa `CurrentUser.requireScope` e filtra os dados pelo resultado.
- **Quem edita quem:** o administrador edita todos. Os demais só editam quem atua exclusivamente nas suas unidades e não é gerente nem administrador. Nome, senha e status valem para todas as unidades da pessoa, por isso um gerente não edita alguém que também atua em outra unidade.
- **O próprio acesso:** ninguém altera os próprios perfis nem se desativa. A empresa sempre mantém um administrador ativo.
- **Permissões dos perfis:** o administrador altera as de Gerente, Recepcionista e Profissional. `role:manage` é exclusiva do Administrador, porque permitiria ampliar o próprio acesso.
- **Catálogo de permissões:** mantido por migrations, porque cada permissão corresponde a uma verificação no código.
- **Auditoria:** um registro sobre alguém de uma só unidade pertence a ela, e o gerente de lá pode consultá-lo. Os que envolvem várias unidades só aparecem para quem consulta a empresa inteira.

## Consequências

Toda tabela futura com `unit_id` deve filtrar por `UnitScope`. Quem atua em duas unidades só pode ser editado por um administrador ou por alguém com permissão nas duas.
