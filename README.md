# 🌵🌺 Flor de Mandacaru

> *Nossa essência floresce de onde viemos.*

**Flor de Mandacaru** é uma floricultura online de inspiração nordestina. Aqui vive o código da loja virtual: um e-commerce que transforma flores em experiências de afeto, conexão e expressão, com a identidade do Nordeste no centro, sem estereótipos e sem clichês.

**Conceito central:** Nordeste que floresce.

> 📚 **Projeto acadêmico** da disciplina de Linguagem de Programação 2 (LP 2). A marca e a loja são fictícias: o foco aqui é a implementação orientada a objetos, API HTTP em Java e persistência local em JSON.

---

## 🌿 Sobre a marca

O mandacaru representa resistência, beleza, adaptação e florescimento. Mesmo em ambientes desafiadores, ele revela flores de enorme delicadeza. É essa a simbologia que guia o projeto: encontrar beleza nas próprias raízes.

| | |
|---|---|
| **Vibrante** | cores expressivas e composições marcantes |
| **Elegante** | equilíbrio, sofisticação e cuidado com os detalhes |
| **Afetuosa** | comunicação acolhedora, sensível e próxima |
| **Autêntica** | identidade nordestina verdadeira |
| **Contemporânea** | visual atual e navegação intuitiva |

Alegre sem ser infantil, sofisticada sem ser distante, regional sem ser folclórica.

---

## 🎨 Identidade visual

**Projeto no Figma:** [Link do Figma](https://www.figma.com/design/1WbOFdXwFkcVwRQJPeCWlh/projeto-LP2?node-id=21-8&t=KGttPTTRuzxkaipR-1)

**Paleta principal**

| Cor | Uso |
|---|---|
| 🌸 Rosa-hibisco | intensidade e delicadeza |
| 🪸 Vermelho-coral | paixão e energia |
| 🟠 Laranja | alegria e calor |
| 🌼 Amarelo-solar | luz e otimismo |
| 🌿 Verde-folhagem | natureza e frescor |

**Apoio:** creme, marfim, bege-areia, tons de palha e madeira.

---

## 🛠️ Tecnologias

| Camada | Tecnologias |
|---|---|
| **Frontend** | HTML5, CSS3 (responsivo, animações), JavaScript (interatividade, validação, carrinho) |
| **Backend** | Java 17, `HttpServer` do JDK, Jackson |
| **Comunicação** | APIs REST |
| **Persistência** | Arquivo JSON local, escrita atômica |
| **Ferramentas** | Visual Studio Code, Git, GitHub |

### Arquitetura

```
┌──────────────┐   REST (JSON)   ┌─────────────────────┐   JSON/arquivos
│   Frontend   │ ◄─────────────► │ Backend Java 17     │ ◄──────────────────┐
│ HTML/CSS/JS  │                 │ HttpServer + Jackson│                    │
└──────────────┘                 └─────────────────────┘               ┌────▼─────┐
                                                                         │backend/  │
                                                                         │dados/    │
                                                                         └──────────┘
```

As decisões de arquitetura, padrões e justificativas SOLID estão em [Padrões de projeto e princípios SOLID](./docs/padroes-e-solid.md).

### Entidades previstas

Produtos · Flores · Buquês · Arranjos · Plantas · Clientes · Usuários · Pedidos · Itens dos pedidos · Pagamentos

### Categorias da loja

Buquês, arranjos florais, flores individuais, plantas ornamentais, vasos, presentes, kits especiais e composições personalizadas.

---

## 📁 Estrutura do repositório

```
flor-de-mandacaru-LP2/
├── backend/                # API Java 17, testes e configuração Maven
│   ├── src/main/java/      # API, serviços, persistência e domínio
│   └── src/test/java/      # testes automatizados JUnit 5
├── frontend/               # páginas, estilos e scripts da loja
│   ├── assets/             # imagens e logotipo
│   ├── css/
│   └── js/
├── docs/                   # contexto da marca, modelagem, diagramas
└── README.md
```

---

## 🚀 Como rodar o projeto

### Pré-requisitos

- JDK 17 instalado e disponível no `PATH` (`java -version`)
- Maven instalado e disponível no `PATH` (`mvn -version`)
- Visual Studio Code com a extensão Live Server para abrir o frontend

### Passo a passo

1. Clone o repositório e entre na pasta:

```bash
git clone https://github.com/ThaisEv/flor-de-mandacaru-LP2.git
cd flor-de-mandacaru-LP2
```

2. Compile o backend Java 17:

```bash
cd backend
mvn clean compile
```

3. Execute os testes automatizados:

```bash
mvn test
```

4. Inicie a API e mantenha este terminal aberto. Por padrão, ela atende na porta `8800`:

```bash
mvn exec:java
```

5. Em outra janela do VS Code, abra `frontend/loja.html` pelo Live Server. Para administrar o catálogo, abra `frontend/admin.html` pelo mesmo servidor.

O frontend usa `http://localhost:8800/api` por padrão. A porta do backend pode ser alterada com `API_PORT`.

O primeiro início cria `backend/dados/estado.json`, contendo coleções para catálogo, cores e suas associações, composições, imagens, clientes, pedidos, pagamentos e sequências. A gravação usa arquivo temporário e substituição atômica. `DATA_DIR` altera o diretório, `IMAGE_STORAGE_ROOT` altera a raiz de imagens (padrão: `imagens/` na raiz do projeto) e `IMAGE_MAX_BYTES` altera o limite por imagem (padrão 5 MiB). O carrinho fica salvo no `localStorage` do navegador.

### Administração do catálogo

Abra `frontend/admin.html` pelo Live Server. O backend expõe `GET /api/admin/items?q=`, `GET /api/admin/items/{TIPO}/{id}`, `POST /api/admin/items`, `PUT /api/admin/items/{id}`, `DELETE /api/admin/items/{TIPO}/{id}`, `GET /api/ornaments` (opções de plantas, cores, papéis, laços e vasos) e `POST /api/admin/colors` (cadastro de cor). Os itens aceitam associações a várias cores; buquês e arranjos também aceitam composição de plantas com quantidades. `POST` e `PUT` aceitam os bytes das imagens na requisição, mas armazenam somente os metadados no JSON e os arquivos em `imagens/`. `GET /api/images/{caminho-relativo}` serve os arquivos. A API não implementa autenticação: a área administrativa não está protegida.

Os códigos (`PLT`, `VAS`, `BUQ`, `ARR`, `PAP`, `LAC`) usam sequências independentes persistidas em `estado.json`, iniciam em `0001`, aceitam mais dígitos e não voltam após exclusão. O ID técnico permanece separado do código comercial. O JSON começa vazio; dados que existam somente no PostgreSQL antigo não são importados automaticamente.

---

### Resultados dos testes

Execução limpa de `mvn clean test` na pasta `backend` em **01/12/2026**: **BUILD SUCCESS**. O Maven compilou os 38 arquivos Java de produção e os 8 arquivos de teste com `--release 17`. Foram executados 55 testes, com 0 falhas, 0 erros e 0 ignorados.

| Classe de teste | Executados | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| `JsonFileRepositoryTest` | 8 | 0 | 0 | 0 |
| `StorageServiceTest` | 5 | 0 | 0 | 0 |
| `ClienteCarrinhoTest` | 8 | 0 | 0 | 0 |
| `ImagemTest` | 8 | 0 | 0 | 0 |
| `ItemPedidoPersonalizacaoTest` | 5 | 0 | 0 | 0 |
| `PagamentoTest` | 6 | 0 | 0 | 0 |
| `ProdutoComposicaoTest` | 8 | 0 | 0 | 0 |
| `SincronizacaoModeloTest` | 7 | 0 | 0 | 0 |
| **Total** | **55** | **0** | **0** | **0** |

#### Casos cobertos por classe

- **`JsonFileRepositoryTest`** (`JsonFileRepository`, `CatalogService` e `OrderService`): cria a estrutura inicial e persiste entre instâncias; mantém sequências de códigos após exclusões e guarda imagens como metadados; aceita várias imagens e gera nomes sequenciais; permite repetir flores numa personalização até o limite do tamanho; administra cores e composições com referências válidas; mantém códigos únicos em cadastros concorrentes; rejeita JSON inválido sem apagar o arquivo; rejeita imagem corrompida mesmo com extensão válida.
- **`StorageServiceTest`** (`StorageService`): grava, resolve e exclui imagens válidas; rejeita bytes vazios, extensões inválidas, conteúdo incompatível e MIME não permitido; impede caminhos absolutos e travessia da raiz; não sobrescreve arquivo existente.
- **`ClienteCarrinhoTest`** (`Cliente`, `Endereco`, `Carrinho` e `ItemCarrinho`): normaliza e valida e-mail e perfil; valida e associa endereços; impede carrinho ativo duplicado; calcula totais e atualiza quantidades; rejeita falta de estoque, item de outro carrinho, preço ou quantidade inválidos.
- **`ImagemTest`** (`Imagem`, `Produto`, `Planta`, `Buque`, `Arranjo`, `Papel` e `Laco`): cria imagem válida e diferencia código de ID; rejeita metadados e nomenclaturas inválidas; gera códigos para as finalidades; organiza imagens por finalidade e imagem principal; impede duplicação, proprietário inválido e repetição sem sequência; exige sequência quando a finalidade se repete; diferencia imagens de categorias distintas; permite imagens em buquê, arranjo, papel e laço.
- **`ItemPedidoPersonalizacaoTest`** (`ItemPedido` e `ItemPersonalizacao`): calcula subtotais; preserva snapshots do produto; restaura pedido sem referência viva ao produto; copia item do carrinho; valida quantidades e preços de itens personalizados posicionados ou agrupados.
- **`PagamentoTest`** (`Pagamento` e integração com `Pedido`): rejeita valor e método inválidos; exige associação ao pedido antes do processamento; aprova o pagamento e atualiza o status do pedido; testa recusa e estorno; confirma que pagamento parcial não quita o pedido; rejeita valor acima do total e associação do mesmo pagamento a dois pedidos.
- **`ProdutoComposicaoTest`** (`Produto`, `CodigoCatalogo`, `Vaso`, `Papel`, `Laco`, `Buque`, `Arranjo` e `ItemComposicao`): valida preço, estoque, identificadores e dimensões; testa disponibilidade e ativação; agrupa componentes e impede ultrapassar o estoque acumulado; valida produtos aceitos por buquês/arranjos e gerenciamento de vaso.
- **`SincronizacaoModeloTest`** (`Cor`, `Planta`, `Vaso`, `Papel`, `TamanhoBuque`, `PosicaoBuque`, `Personalizacao`, `Carrinho`, `Pedido`, `Buque` e `Arranjo`): associa cores sem duplicação e permite compartilhá-las; remove cores de plantas sem flor; verifica quantidades e layout dos tamanhos de buquê; rejeita ordens e coordenadas duplicadas; exige posições únicas e grade completa ao fechar pedido; preserva snapshots de produto, endereço e composição; mantém quantidade agrupada em arranjos sem posição ou tamanho de buquê.

Os testes são agrupados por comportamento e integração do domínio; não há um arquivo de teste separado para cada classe de produção.

---

## 👥 Equipe

 Thais Evelin Barbosa da Silva (ThaisEv) - 20250039913

---

<p align="center">
  <b>FLOR DE MANDACARU</b><br>
  <i>Nossa essência floresce de onde viemos.</i> 🌵
</p>
