# 31. Área do profissional no aplicativo

Data: 2026-12-28. Situação: aceita. Complementa os ADRs 10, 12 e 30.

## Decisão

- **Quem entra:** a área aparece para quem tem o usuário ligado a um cadastro de profissional ativo (`/me/professional`), qualquer que seja o perfil. Uma gerente que também atende vê só a própria agenda.
- **Mesmas rotas do sistema web:** agenda, atendimento, ficha de saúde e comissões usam as rotas que já existiam, com o alcance que a API já dava ao profissional.
- **Clientes:** `/me/clients` lista quem a pessoa atende ou já atendeu nas unidades em que tem permissão, só com o nome. A procura também é só pelo nome, porque procurar por telefone ou CPF confirmaria um dado que ela não vê.
- **`schedule-block:own`:** permissão nova para bloquear a própria agenda. O perfil Profissional começa sem ela, porque fechar horário muda o que a recepção pode vender. O fechamento da unidade inteira continua com a gerência e a recepção.
- **Bloqueio não cancela:** os horários já marcados continuam. O aplicativo diz quantos são e pede para avisar a recepção.
- **Cancelar fica com a recepção:** o aplicativo oferece só as mudanças de um atendimento em andamento.

## Consequências

Quem só tem o perfil Profissional, sem o cadastro ligado ao usuário, não vê a área. A tela explica o que pedir ao administrador.

Uma permissão nova vale no aplicativo depois que a sessão é renovada, em até 15 minutos ou ao abrir de novo.
