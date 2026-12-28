# 33. Endereço pelo CEP

Data: 2026-12-28. Situação: aceita.

## Contexto

A API de busca de CEP dos Correios só atende empresas com contrato comercial que inclua esse serviço, e usa um acesso ligado ao contrato.

## Decisão

- **ViaCEP:** serviço público e gratuito, sem cadastro. Só a classe `ViaCep` o conhece, então trocar pelos Correios, se houver contrato, não muda as telas nem o endpoint.
- **Pela nossa API:** o navegador chama `GET /api/v1/postal-codes/{cep}`, e o servidor consulta o ViaCEP. Só o CEP sai do sistema, sem dizer de quem é.
- **Cache de 30 dias no Redis:** o ViaCEP bloqueia quem consulta demais.
- **Quem consulta:** quem cadastra clientes ou unidades.
- **A consulta ajuda, mas não obriga:** se o CEP não existir ou o serviço não responder, a tela avisa e a pessoa preenche o endereço. O número e o complemento nunca são trocados.

## Consequências

O ViaCEP não promete disponibilidade. Uma rua nova pode demorar a aparecer nele.
