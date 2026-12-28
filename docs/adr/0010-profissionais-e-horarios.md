# 10. Profissionais, horários e bloqueios

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Unidades:** o profissional pode atuar em várias. O cadastro vale para todas, então só o edita quem gerencia todas as unidades dele. Os horários são de cada unidade, e o gerente de lá os edita.
- **Acesso:** entrar no sistema é opcional. Quando existe, o cadastro aponta para um usuário, e cada usuário pertence a no máximo um profissional.
- **Dados pessoais:** telefone, e-mail e usuário ligado só aparecem para quem edita profissionais. A auditoria guarda só os nomes desses campos.
- **Horários de trabalho:** são períodos semanais no horário local da unidade. O almoço é o espaço entre dois períodos. Uma restrição do PostgreSQL impede períodos sobrepostos da mesma pessoa, inclusive entre unidades. A comparação usa o horário local, mesmo quando as unidades têm fusos diferentes.
- **Bloqueios:** cobrem folgas, férias e feriados. Valem para um profissional ou para a unidade inteira, sempre em uma só unidade. São informados no horário local e gravados em UTC.
- **Apagar:** um bloqueio pode ser apagado, porque é só uma marcação na agenda. A auditoria guarda o período e quem apagou, mas não o motivo, que pode falar da vida da pessoa.

## Consequências

Férias de quem atua em duas unidades exigem um bloqueio em cada uma. Comissão própria do profissional e metas ficam para as Fases 3 e 4. Quando houver agendamentos, mudar horários ou bloquear um período precisará avisar sobre os que já estão marcados.
