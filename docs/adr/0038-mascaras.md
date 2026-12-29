# 38. Máscaras de telefone, CPF, CNPJ e CEP

Data: 2026-12-29. Situação: aceita. Complementa o ADR 5.

## Decisão

- **No banco, só o que importa:** telefone, CPF, CNPJ e CEP ficam sem pontuação. O telefone perde também o código do Brasil, e o de outro país mantém o `+` na frente. O CNPJ novo tem letras, que ficam em maiúsculas.
- **A API aceita com ou sem máscara:** quem limpa é o servidor, em `PhoneFormat.normalize`, no `Address` e no `Supplier`. Assim vale para a web, o aplicativo e qualquer outra integração.
- **As telas põem a máscara:** `packages/masks` formata enquanto a pessoa digita e também o que vem da API. A web e o aplicativo usam as mesmas funções.
- **Cadastros antigos:** a migração V30 limpa os que já existiam.

## Consequências

Quem lê os dados fora do sistema, como em uma consulta direta ao banco, recebe os números sem pontuação.
