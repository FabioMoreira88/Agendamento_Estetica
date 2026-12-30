# 36. Imagens das unidades

Data: 2026-12-29. Situação: aceita.

## Decisão

- **Uma imagem por unidade e uma da empresa:** a da empresa vale para as unidades sem imagem própria e para quem atua em várias e não escolheu uma.
- **Só para a equipe, na web:** gerente, recepcionista e profissional veem a imagem no topo e no fundo. O administrador não a vê, mesmo com uma unidade escolhida.
- **No aplicativo:** desde 2026-12-30, o cliente e o profissional veem a mesma imagem no topo das telas principais e no fundo. Para o cliente de um estabelecimento com várias unidades, vale a que ele está marcando ou a do próximo horário dele. Sem nenhuma das duas, vale a da empresa.
- **Dois caminhos, uma imagem só:** ela pode ser definida no cadastro da unidade ou no menu Imagens, que mostra todas juntas e guarda a da empresa.
- **No banco:** são poucas e pequenas, então ficam no PostgreSQL e entram no mesmo backup. Não há outro serviço para manter.
- **Só PNG na API:** o navegador diminui a imagem escolhida para até 600 pixels e converte para PNG, o que também apaga o local gravado em fotos de celular. O servidor confere o conteúdo, não o nome do arquivo. SVG não é aceito, porque pode conter código.
- **Leitura pública:** a página pede a imagem sem o token. É a marca do estabelecimento, não um dado pessoal, e o endereço tem um id aleatório.
- **Trocar cria outro id:** assim o navegador pode guardar cada imagem sem mostrar uma antiga.
- **Permissão:** a mesma de gerenciar unidades, que vale na empresa inteira.

## Consequências

Se o sistema passar a guardar muitas fotos, como as de antes e depois dos atendimentos, elas não devem usar esta tabela nem a leitura pública.
