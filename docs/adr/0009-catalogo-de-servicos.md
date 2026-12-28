# 9. Catálogo de serviços, salas e equipamentos

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Alcance:** serviços, preços, durações e categorias valem para a empresa inteira. Por isso, `catalog:manage` só tem efeito para quem a recebe em todas as unidades. Salas e equipamentos pertencem a uma unidade, e `resource:manage` é conferida nela.
- **Padrão:** só o Administrador edita. Os outros perfis da equipe consultam.
- **Valores internos:** custo estimado e comissão só aparecem para quem edita o catálogo. A comissão é uma porcentagem do preço ou um valor fixo, e por enquanto só fica guardada. O cálculo vem na Fase 3.
- **Exigências:** o serviço exige tipos de recurso, como Sala de massagem, e não uma sala específica. A agenda reservará um recurso livre de cada tipo.
- **Intervalo:** é o tempo de preparo depois do atendimento. Ocupa o profissional e a sala, mas não o cliente.
- **Desativação:** nada é apagado, para manter o histórico. Uma categoria ou um tipo em uso não pode ser desativado. A unidade e o tipo de uma sala não mudam: cadastra-se outra.

## Consequências

Mudar o preço ou a duração não alterará agendamentos já feitos, porque eles guardarão os valores do momento da marcação. Se uma unidade precisar de preço próprio, será preciso criar uma tabela de exceções por unidade.
