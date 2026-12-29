# 36. Imagens das unidades

Data: 2026-12-29. Situação: aceita.

## Decisão

- **Uma imagem por unidade e uma da empresa:** a da empresa vale para as unidades sem imagem própria e para quem vê todas as unidades.
- **No banco:** são poucas e pequenas, então ficam no PostgreSQL e entram no mesmo backup. Não há outro serviço para manter.
- **Só PNG na API:** o navegador diminui a imagem escolhida para até 600 pixels e converte para PNG, o que também apaga o local gravado em fotos de celular. O servidor confere o conteúdo, não o nome do arquivo. SVG não é aceito, porque pode conter código.
- **Leitura pública:** a página pede a imagem sem o token. É a marca do estabelecimento, não um dado pessoal, e o endereço tem um id aleatório.
- **Trocar cria outro id:** assim o navegador pode guardar cada imagem sem mostrar uma antiga.
- **Permissão:** a mesma de gerenciar unidades, que vale na empresa inteira.

## Consequências

Se o sistema passar a guardar muitas fotos, como as de antes e depois dos atendimentos, elas não devem usar esta tabela nem a leitura pública.
