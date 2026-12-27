# 4. Padrões da API

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Erros:** todo erro segue a RFC 9457, com um `code` estável para o código e um `detail` em português para o usuário.
- **Edição:** `PATCH` altera só os campos enviados e exige a `version` lida antes. Se outra pessoa editou no meio-tempo, a resposta é 409 com `STALE_VERSION`.
- **Exclusão:** unidades são desativadas com `active: false`. Não há `DELETE`.
- **Auditoria:** cada módulo registra suas ações por `AuditTrail`, na mesma transação da alteração. Um gatilho no banco recusa mudar ou apagar registros.
- **Contrato:** `packages/api-client/openapi.json` é gerado da API, e o cliente TypeScript é gerado dele. O arquivo gerado em TypeScript não vai para o Git.

## Consequências

Web e mobile tratam erros e conflitos de um só jeito. A auditoria não pode receber senhas, tokens nem dados de saúde, porque nunca é apagada.
