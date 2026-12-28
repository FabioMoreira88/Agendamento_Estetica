# 11. Agendamentos, horários livres e lista de espera

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Serviços em sequência:** um agendamento tem um cliente, uma unidade e um ou mais serviços seguidos, cada um com seu profissional. Preço, duração e intervalo são copiados na marcação e não mudam com o catálogo.
- **Uma regra só:** a classe `DayAgenda` calcula os horários livres e também aceita ou recusa a marcação. Ela não acessa o banco, então a regra é testada sozinha.
- **O que ocupa a agenda:** o serviço precisa caber no horário de trabalho e fora dos bloqueios. O intervalo de preparo ocupa o profissional e a sala, mas pode passar do fim do expediente. Entre dois serviços do mesmo atendimento ele não existe, se o profissional ou a sala for o mesmo.
- **Salas e equipamentos:** o sistema escolhe um livre de cada tipo exigido e mantém o cliente na mesma sala quando possível.
- **Sem conflito:** as marcações de uma unidade são feitas uma por vez, com uma trava do PostgreSQL. Restrições de exclusão no banco impedem que o profissional, a sala ou o equipamento tenha dois atendimentos ao mesmo tempo, inclusive entre unidades. Não há encaixe sobre horário ocupado, para nenhum perfil.
- **Situações:** Pendente, Confirmado, Em atendimento e Concluído. O check-in também pode vir direto de Pendente. Cancelado e Falta só existem antes do check-in, liberam o horário e não se desfazem. O cancelamento exige motivo.
- **Cliente em dois lugares:** quando o cliente já tem outro atendimento no horário, o sistema avisa e pede confirmação.
- **Acesso:** recepção e gerência trabalham na agenda da unidade. O profissional vê só os próprios atendimentos, sem o telefone do cliente, e pode registrar a chegada e a conclusão.
- **Histórico:** cada mudança fica no agendamento, com autor e motivo. A auditoria não guarda o motivo nem as observações, que podem falar da vida da pessoa.
- **Lista de espera:** depois de um cancelamento ou de uma falta, mostra por ordem de chegada quem cabe na vaga. Nada é marcado sozinho.
- **Mudanças na agenda:** bloquear um período ou mudar horários de trabalho não desmarca ninguém, só informa quantos agendamentos foram atingidos. Desativar um profissional ou tirá-lo de uma unidade é recusado enquanto ele tiver agendamentos futuros lá.
- **Dependências:** o módulo `scheduling` consulta clientes, catálogo e profissionais. O caminho inverso usa a interface `BookedTimes`, que pertence ao módulo de profissionais e é implementada pela agenda.

## Consequências

A tela oferece horários de 15 em 15 minutos. A trava por unidade limita a marcação a uma por vez em cada endereço, o que é suficiente para o volume de um estabelecimento. Avisos ao cliente, agendamento pelo próprio cliente e sinal de pagamento ficam para outras fases. Desativar uma sala não confere os agendamentos que já a reservaram.
