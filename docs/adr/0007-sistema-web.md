# 7. Sistema web

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Mesmo endereço:** o navegador chama a API em `/api`, no mesmo domínio do sistema. O Nginx encaminha em produção e o Next.js em desenvolvimento. Assim o cookie de renovação funciona sem CORS.
- **Sessão:** o token de acesso fica só na memória da página. O de renovação fica no cookie `HttpOnly`, que o JavaScript não lê. Quando o token de acesso vence, `lib/session.ts` renova uma vez e repete a chamada.
- **Telas no navegador:** as páginas são estáticas e buscam os dados na API com o cliente gerado do contrato OpenAPI. O servidor do Next.js não guarda sessão nem conhece dados de clientes.
- **Regras na API:** a interface esconde o que a pessoa não pode usar, mas quem decide é a API. Validações, cálculos e erros por campo vêm dela.
- **Menu:** só mostra módulos que já funcionam.
- **Componentes:** shadcn/ui, copiados para `components/ui` com o tema do projeto. Formulários usam os campos nativos do HTML, sem biblioteca adicional.
- **Link de acesso:** o segredo vai depois do `#` do endereço, parte que o navegador não envia ao servidor nem aparece em logs.
- **Unidade em uso:** a escolha do topo fica salva no navegador e filtra as listas. Ela não dá acesso a nada.

## Consequências

Uma política de conteúdo que limite scripts exigiria páginas geradas a cada acesso, por isso ficou de fora. A atual impede que o sistema seja aberto dentro de outro site. A integração de pagamento deve reavaliar esse ponto.
