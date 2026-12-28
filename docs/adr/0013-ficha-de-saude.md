# 13. Ficha de saúde

Data: 2026-12-28. Situação: aceita.

## Decisão

- **Acesso:** o gerente e o administrador abrem qualquer ficha. O profissional abre só a de clientes com quem tem atendimento que não foi cancelado nem virou falta. A recepção não abre nenhuma. Fabio decidiu assim em 28/12/2026, e o administrador pode mudar nas permissões `health-record:manage` e `health-record:own`.
- **Consentimento:** a ficha só pode ser preenchida ou aberta enquanto vale o termo de dados de saúde. A retirada esconde o conteúdo na hora, mas não o apaga.
- **Registro de leitura:** abrir, salvar e apagar gravam na auditoria quem fez e quando. Se o registro falhar, a ficha não é mostrada. O conteúdo e os nomes dos campos nunca vão para a auditoria nem para os logs.
- **Versões:** cada alteração cria outra versão, e o banco recusa mudar as existentes.
- **Exclusão:** quem tem `health-record:manage` apaga todas as versões a pedido do cliente. É a única exclusão definitiva de dados de clientes no sistema.
- **Campo vazio:** aparece como "Não perguntado", para não ser confundido com "nenhuma".
- **Isolamento:** o módulo `health` não oferece interface para os outros. A tela do agendamento só mostra um link.

## Consequências

O banco não cifra os campos da ficha. A proteção em repouso depende do disco e das cópias de segurança cifrados na hospedagem, a definir na implantação. O prazo de guarda e o texto do termo precisam de revisão de um advogado.
