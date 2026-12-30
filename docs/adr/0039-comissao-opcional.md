# 39. Comissão opcional

Data: 2026-12-30. Situação: aceita.

## Contexto

Há estabelecimentos que não pagam comissão. Para eles, a tela, os campos e os relatórios de comissão só atrapalham.

## Decisão

- **Uma escolha para a empresa inteira:** fica em `company_setting`, uma tabela de uma linha só, no módulo Organization. Vem ligada, para nada mudar em quem já usa.
- **Desligar vale para os próximos atendimentos:** um serviço concluído com a comissão desligada nunca gera comissão, mesmo que ela seja ligada depois.
- **Nada é apagado:** as regras e as comissões já geradas ficam guardadas, continuam acompanhando os pagamentos dos clientes e podem ser pagas em Configurações, "Ver comissões antigas".
- **As telas seguem o perfil:** a API informa a escolha em `GET /me`, que a web e o aplicativo já leem ao abrir. Sem comissão, somem o menu, a aba do aplicativo, os campos do serviço e o relatório.
- **Os valores que existirem continuam à vista:** no fluxo de caixa, nos indicadores e nos relatórios, a comissão só some quando é zero no período. Sem isso, o resultado mostrado não fecharia com as parcelas.
- **Permissão:** a mesma de gerenciar unidades, que vale na empresa inteira.

## Consequências

Se um dia uma unidade pagar comissão e outra não, a escolha precisará passar a ser por unidade.
