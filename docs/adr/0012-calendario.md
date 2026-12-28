# 12. Calendário

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Uma unidade por vez:** cada unidade tem seu fuso e seus profissionais. Com todas as unidades escolhidas, a agenda abre na lista do dia.
- **Dia:** uma coluna de tempo por profissional, com horário de trabalho, bloqueios e atendimentos.
- **Semana:** com um profissional, sete colunas de tempo. Com todos, cada dia é uma lista, porque há atendimentos simultâneos.
- **Mês:** só a contagem de cada dia. A API tem um endpoint próprio para isso, que não carrega clientes nem serviços.
- **Consulta única:** `/calendar` devolve profissionais, atendimentos e bloqueios juntos, em horário local. O profissional recebe só a própria coluna, mesmo sem permissão para ver os cadastros da equipe.
- **Cancelamentos e faltas:** não aparecem no calendário, porque liberam o horário. Continuam na lista do dia.
- **Atalho para marcar:** clicar em um espaço livre abre o novo agendamento com profissional e horário preenchidos. Quem confirma a vaga continua sendo a consulta de horários livres.
- **Sem biblioteca de calendário:** as três visões são componentes próprios e pequenos, com o mesmo estilo e a mesma acessibilidade do resto do sistema.

## Consequências

A tela se atualiza a cada minuto, sem conexão permanente com o servidor. O intervalo de preparo não aparece desenhado. Arrastar um atendimento para remarcar não existe por enquanto.
