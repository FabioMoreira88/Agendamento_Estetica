# 34. O e-mail identifica o cliente

Data: 2026-12-28. Situação: aceita. Altera o ADR 0027.

## Contexto

Quem já era cliente e criava a conta no aplicativo ficava com dois cadastros, mesmo depois de a equipe ligar os dois.

## Decisão

- **E-mail único:** dois cadastros não podem ter o mesmo e-mail, sem diferença entre maiúsculas e minúsculas. O banco garante. O e-mail continua opcional.
- **Conta nova no aplicativo:** se já há um cadastro com o e-mail confirmado pelo código, a conta usa esse cadastro, que recebe o nome e o telefone informados. Volta a ficar ativo, e um pedido antigo de exclusão cai.
- **Cadastro na web:** um e-mail repetido é avisado com o nome de quem o tem. A recepção confirma, e o cadastro existente recebe só os campos preenchidos. Sem a confirmação, um e-mail digitado errado trocaria os dados de outra pessoa.
- **Telefone igual não basta:** a equipe continua conferindo, porque uma família pode dividir o número, e quem sabe um telefone não prova que é o dono.
- **Dois cadastros ligados:** o que já existia recebe o nome, o telefone e o e-mail da conta. O outro sai da lista de clientes e continua acessível pela página do principal. Nada é fundido, para o histórico financeiro não mudar.
- **Exclusão da conta:** um cadastro que já existia antes dela nunca é apagado na hora. Fica marcado para a equipe avaliar.
- **Telefone de pessoas:** precisa ter DDD e todos os números. Unidades e fornecedores continuam aceitando números como 0800.

## Consequências

Quem lê o e-mail de um cadastro alcança o histórico dele. Por isso a recepção precisa conferir o e-mail ao cadastrar.

Pessoas da mesma família não podem dividir um e-mail. O cadastro dos filhos, por exemplo, fica sem ele.

A migração V27 deixa cada e-mail repetido em um cadastro só e anota nas observações dos outros qual era.
