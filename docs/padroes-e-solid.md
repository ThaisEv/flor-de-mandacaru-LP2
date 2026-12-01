# Padrões de projeto e princípios SOLID

Este documento registra as decisões arquiteturais que existem no código Java, por que foram escolhidas para a Flor de Mandacaru e onde ainda há acoplamentos que podem ser reduzidos. Os exemplos referem-se ao backend atual, que usa `HttpServer` e persiste o estado em JSON.

## Padrões e estruturas adotados

| Padrão/estrutura | Onde aparece | Justificativa |
|---|---|---|
| **Repository** | `JsonFileRepository` | Concentra inicialização, leitura, bloqueio e gravação atômica do arquivo. Isso evita espalhar operações de arquivo e sincronização pelos endpoints. Os serviços ainda conhecem a estrutura JSON (`ObjectNode` e nomes de coleções), portanto a abstração do repositório é parcial. |
| **Service Layer** | `CatalogService` e `OrderService` | Reúne casos de uso do catálogo e dos pedidos fora do adaptador HTTP. `ApiServer` encaminha as rotas para esses serviços e converte exceções em respostas HTTP. A separação deixa o fluxo de negócio mais fácil de localizar e exercitar. |
| **Injeção pelo construtor** | Construtores de `CatalogService` e `OrderService`; composição em `ApiServer` | Dependências são passadas explicitamente, em vez de serem criadas dentro dos serviços. Os testes conseguem fornecer repositórios e diretórios temporários. A aplicação instancia as implementações reais no ponto de composição; não usa contêiner de DI. |
| **Modelo de domínio com invariantes** | `Produto`, `Pedido`, `Personalizacao`, `ColecaoImagens` e classes relacionadas | As entidades validam regras perto dos dados que protegem, como preço e estoque não negativos, transições válidas de pedido e imagens pertencentes ao proprietário correto. Isso reduz estados inválidos e mantém as regras fora do código de interface. |

Não se atribui ao projeto o uso de padrões como Factory ou Strategy: eles não estão implementados no backend atual.

## Aplicação de SOLID

| Princípio | Aplicação no projeto | Justificativa e limite atual |
|---|---|---|
| **S — Responsabilidade única** | `OrderService` concentra casos de uso de pedidos; `CatalogService` trata casos de uso de catálogo; `JsonFileRepository` cuida do arquivo JSON; `StorageService` cuida dos arquivos de imagem. | Separar HTTP, regras de aplicação, persistência e armazenamento torna cada fluxo mais localizável. `ApiServer` ainda concentra roteamento, CORS, serialização das respostas e entrega de imagens; separar esses adaptadores seria uma evolução possível. |
| **O — Aberto/fechado** | `Produto` define comportamento comum e exige que cada subtipo forneça seu prefixo; `Buque` e `Arranjo` implementam a capacidade específica `Componivel`. | Novas variações de comportamento podem ser expressas por subtipos ou interfaces sem colocar todos os métodos em `Produto`. O cadastro de novos tipos também exige alterar mapas e roteamento em `CatalogService`/`ApiServer`, então a extensão do catálogo ainda não é totalmente fechada para modificação. |
| **L — Substituição de Liskov** | `Planta`, `Vaso`, `Buque` e `Arranjo` são subtipos de `Produto`. | Os subtipos preservam operações gerais de produto — identificação, preço, estoque e disponibilidade — e especializam apenas dados e regras próprios. Buquês e arranjos compartilham a interface de composição sem alterar o contrato de `Produto`. |
| **I — Segregação de interfaces** | `Componivel` é implementada somente por `Buque` e `Arranjo`; `ImagemAssociavel` marca entidades que podem ser proprietárias de imagens. | Produtos que não têm composição não recebem operações irrelevantes. A interface de imagens é um marcador de domínio, sem métodos que obriguem proprietários diferentes a oferecer operações artificiais. |
| **D — Inversão de dependência** | `CatalogService` e `OrderService` recebem suas dependências por construtor, e `ApiServer` instancia as implementações concretas no ponto de composição. | A criação fica fora dos casos de uso e os testes podem fornecer instâncias isoladas. O princípio é parcial: os serviços ainda declaram dependência de `JsonFileRepository` e `StorageService`, não de portas próprias; além disso, o formato JSON é conhecido pelo serviço. Uma futura troca de persistência exige extrair contratos de repositório e modelos de entrada/saída independentes de Jackson. |

## Caminho de evolução

Se a persistência mudar de JSON para PostgreSQL ou outra tecnologia, a próxima etapa arquitetural é definir interfaces de repositório na camada de aplicação, fazer os serviços dependerem dessas interfaces e implementar adaptadores para JSON e SQL. A mudança deve preservar os casos de uso e ser acompanhada por testes dos adaptadores e da API. Para reduzir a responsabilidade de `ApiServer`, rotas, serialização HTTP e entrega de imagens também podem ser movidas para adaptadores separados.

## Referências no código

- [`Produto`](../backend/src/main/java/br/com/flordemandacaru/model/Produto.java), [`Componivel`](../backend/src/main/java/br/com/flordemandacaru/interfaces/Componivel.java) e [`ImagemAssociavel`](../backend/src/main/java/br/com/flordemandacaru/model/ImagemAssociavel.java): abstrações do domínio.
- [`ApiServer`](../backend/src/main/java/br/com/flordemandacaru/infrastructure/api/ApiServer.java): composição da aplicação e adaptador HTTP.
- [`CatalogService`](../backend/src/main/java/br/com/flordemandacaru/infrastructure/service/CatalogService.java) e [`OrderService`](../backend/src/main/java/br/com/flordemandacaru/infrastructure/service/OrderService.java): casos de uso.
- [`JsonFileRepository`](../backend/src/main/java/br/com/flordemandacaru/infrastructure/data/JsonFileRepository.java) e [`StorageService`](../backend/src/main/java/br/com/flordemandacaru/infrastructure/storage/StorageService.java): persistência e arquivos.
- [`diagrama-classes.puml`](./modelagem/diagrama-classes.puml): hierarquia e interfaces do domínio.
