# 3. Versões da stack

Data: 2026-12-27. Situação: aceita.

## Decisão

Usar a versão estável mais recente de cada tecnologia, com estas exceções:

| Tecnologia | Versão | Motivo |
| --- | --- | --- |
| PostgreSQL | 18 | A 19 ainda está na primeira versão |
| TypeScript | 6.0 | O `typescript-eslint`, usado pelo Next.js, ainda não aceita a 7 |
| ESLint | 9 | Três plugins usados pelo `eslint-config-next` ainda não declaram suporte à 10 |
| React | 19.3.0 | Mesma versão do Expo 58, para compartilhar código com o aplicativo |

## Consequências

O ESLint 9 já aparece como descontinuado no npm. Atualizar ESLint e TypeScript assim que os plugins aceitarem as versões novas.
