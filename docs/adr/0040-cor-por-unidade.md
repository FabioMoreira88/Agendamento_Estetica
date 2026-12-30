# 40. Cor por unidade

Data: 2026-12-30. Situação: aceita.

## Decisão

- **Cada unidade escolhe a cor no cadastro:** fica em `unit.color`. Sem escolha, vale o roxo de sempre.
- **Uma paleta fechada, e não uma cor livre:** são oito cores. Um teste confere que o texto continua legível em cada uma, o que não dá para garantir com uma cor qualquer.
- **A API guarda só o nome da cor:** o matiz de cada uma fica em `packages/api-client/src/unit-colors.ts`, usado pela web e pelo aplicativo, que montam todos os tons a partir dele.
- **Na web:** vale a unidade escolhida no topo, inclusive para o administrador. Em "Todas as unidades" e na tela de entrada fica o roxo. Quem tem uma unidade só vê sempre a cor dela.
- **No aplicativo:** segue a mesma unidade da imagem (veja a ADR 36): para o cliente, a que ele está marcando ou a do próximo horário dele. O profissional que atua em várias vê o roxo.
- **O que não muda:** as cores de Financeiro, Serviços e equipe e das situações, como erro e sucesso. Os PDFs e o ícone do aplicativo também ficam no roxo, porque são os mesmos para a empresa inteira.

## Consequências

Para incluir uma cor, basta um valor novo em `UnitColor`, na restrição da coluna e em `unit-colors.ts`.
