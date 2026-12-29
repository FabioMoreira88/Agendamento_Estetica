# 27. Conta do cliente

Data: 2026-12-28. Situação: aceita, alterada em parte pelos [ADR 0034](0034-email-identifica-o-cliente.md) e [0035](0035-permissoes-do-cliente.md).

## Decisão

- **Cadastro aberto:** qualquer pessoa cria a própria conta e confirma o e-mail com um código de 6 dígitos. O código vale 15 minutos, serve uma vez e para de valer depois de 5 erros. Fica no Redis, nunca no banco nem no log.
- **Mesma resposta para todos:** pedir um código não revela se o e-mail já tem conta. Quem já tem recebe um e-mail dizendo isso.
- **Senha esquecida:** o cliente recupera sozinho, com outro código. A equipe continua usando o link gerado por um administrador, porque a conta dela alcança dados de outras pessoas.
- **Cliente não tem permissões:** o perfil `CLIENT` dá só a autoridade `ROLE_CLIENT`, aceita apenas em `/me`. Nenhum endpoint da equipe responde a ele.
- **Conta nova, cadastro novo:** saber o telefone de alguém não pode bastar para ver o histórico dessa pessoa. O sistema aponta os cadastros parecidos, e a recepção decide se são da mesma pessoa.
- **Cadastros não são fundidos:** ligar faz a conta alcançar os dois, e o antigo recebe os próximos agendamentos. Assim o histórico financeiro não muda, e a ligação pode ser desfeita.
- **Exclusão:** o cliente exclui a conta sozinho, desde que não tenha horário marcado. O cadastro que nunca foi usado perde os dados pessoais na hora. O que tem histórico fica marcado para a equipe avaliar, porque há registros com prazo legal de guarda.
- **Consentimentos:** o cliente lê, aceita e retira os próprios termos.
- **Módulo `mail`:** o envio por SMTP saiu dos avisos, porque os códigos também precisam dele. O código é enviado na hora, sem histórico, e a falha aparece para quem pediu.
- **`ClientRecords`:** cada módulo responde se tem registros de um cliente. O cadastro não precisa conhecer agenda, saúde nem pacotes.

## Consequências

Sem um serviço de e-mail configurado, ninguém cria conta nem recupera a senha. A equipe não é afetada.

O prazo de guarda de cada tipo de registro ainda depende de orientação jurídica. Até lá, a equipe avalia os pedidos de exclusão um a um.
