# 30. Aplicativo de celular

Data: 2026-12-28. Situação: aceita. Complementa os ADRs 27 e 29.

## Decisão

- **Um aplicativo só:** Expo e React Native, com as telas escolhidas pelo perfil de quem entrou. O cliente é o primeiro. Quem é só da equipe recebe a orientação de usar o sistema web até a área do profissional chegar.
- **Mesma API e mesmos tipos:** as chamadas vêm de `packages/api-client`, como na web. Valores, prazos e permissões são calculados no servidor. O aplicativo só mostra.
- **Sessão:** o token de renovação fica no chaveiro do iOS ou no Keystore do Android, e o de acesso só na memória. Uma queda de internet não desconecta a pessoa. Sair apaga o que estava na memória, porque outra pessoa pode usar o mesmo aparelho.
- **Nada guardado para uso sem internet:** horários e valores mudam, e dados pessoais não ficam gravados no aparelho.
- **Fuso da unidade:** as datas aparecem no horário da unidade, e não no do aparelho.
- **Endereço do sistema:** `EXPO_PUBLIC_API_URL`. No desenvolvimento, é o computador que abriu o aplicativo. A versão de produção não é gerada sem `https://`.
- **Versão de navegador só para testes:** o mesmo código roda no Playwright, em tamanho de celular, contra o sistema completo. Ela não é publicada.
- **Módulos nativos com a versão do Expo:** o `pnpm-workspace.yaml` fixa os que chegam por dependências indiretas, para o JavaScript combinar com o que vem no aparelho.

## Consequências

O teste no navegador não cobre o que é próprio do aparelho, como o armazenamento seguro, o teclado e a barra do sistema. Isso precisa ser conferido em um celular antes de publicar.

A caixa de e-mail de teste (`--profile mail`) existe para os testes e para o desenvolvimento, e nunca acompanha a produção.
