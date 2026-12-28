# 18. Pacotes por camada dentro de cada módulo

Data: 2026-12-28. Situação: aceita.

## Contexto

Cada módulo guardava todas as suas classes em um só pacote, `internal`. Com o crescimento dos módulos ficou difícil achar uma classe.

## Decisão

Os módulos continuam os mesmos. Dentro de cada um, as classes ficam em pacotes por camada, no padrão MVC. O papel da View é do frontend em Next.js, que recebe os DTOs.

| Pacote | O que guarda |
| --- | --- |
| `controller` | Endpoints REST |
| `service` | Regras de negócio e transações |
| `repository` | Acesso ao banco com Spring Data JPA |
| `entity` | Entidades JPA |
| `enums` | Enumerações |
| `dto` | Entradas e saídas da API e resultados de consultas |
| `mapper` | Conversão de entidade para DTO |
| `specification` | Filtros de busca |
| `validation` | Validações próprias, como a do CPF |
| `listener` | Reação a eventos de outros módulos |
| `config` | Configuração do Spring |
| `exception` | Erros da API, em `shared` |

Um módulo só tem os pacotes de que precisa. A raiz do módulo guarda o que os outros podem usar: interfaces, resumos e eventos. A única camada aberta aos demais é `sales.enums`, por causa da forma de pagamento.

O `LayerTests` verifica onde ficam controllers, services, repositories, entidades e enums, e impede que um controller use uma entidade ou um repository. O `ModularityTests` continua verificando os limites entre os módulos.

## Consequências

As classes de um módulo passam a ser `public`, porque estão em pacotes diferentes. O limite entre os módulos deixa de contar com o compilador e depende do `ModularityTests`.

Não há mapeamento em XML, porque a persistência usa JPA. Os textos da API ainda estão no código, em português. Um pacote de traduções faz sentido quando houver um segundo idioma.
