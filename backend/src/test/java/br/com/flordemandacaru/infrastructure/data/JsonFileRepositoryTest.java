package br.com.flordemandacaru.infrastructure.data;

import static org.junit.jupiter.api.Assertions.*;

import br.com.flordemandacaru.infrastructure.service.CatalogService;
import br.com.flordemandacaru.infrastructure.service.OrderService;
import br.com.flordemandacaru.infrastructure.storage.StorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonFileRepositoryTest {

    @TempDir
    Path temp;

    @Test
    void criaEstruturaValidaEPersisteEntreInstancias() throws Exception {
        Path data = temp.resolve("dados/estado.json");
        JsonFileRepository first = new JsonFileRepository(data);
        var initial = first.ler();
        assertTrue(initial.path("plantas").isArray());
        assertEquals(5, initial.path("tamanhosBuque").size());
        var layouts = new CatalogService(
            first,
            new StorageService(temp)
        ).bouquetSizes();
        var medium = layouts
            .stream()
            .filter(size -> size.get("codigo").equals("P"))
            .findFirst()
            .orElseThrow();
        assertTrue(medium.get("layout") instanceof java.util.List<?>);
        var firstPosition = ((java.util.List<?>) medium.get("layout")).get(0);
        assertTrue(firstPosition instanceof java.util.Map<?, ?>);
        assertEquals(2, ((java.util.Map<?, ?>) firstPosition).get("linha"));
        assertEquals(true, medium.get("layoutCompleto"));
        first.atualizar(s -> {
            s.put("marcador", 42);
            return null;
        });
        JsonFileRepository restarted = new JsonFileRepository(data);
        assertEquals(42, restarted.ler().path("marcador").asInt());
        assertTrue(Files.readString(data).startsWith("{"));
    }

    @Test
    void codigosNaoReutilizamExclusoesEImagemFicaComoMetadado() throws Exception {
        JsonFileRepository store = new JsonFileRepository(
            temp.resolve("dados/estado.json")
        );
        CatalogService service = new CatalogService(
            store,
            new StorageService(temp)
        );
        byte[] png;
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(
                new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB),
                "png",
                out
            );
            png = out.toByteArray();
        }
        String image = Base64.getEncoder().encodeToString(png);
        ObjectMapper mapper = new ObjectMapper();
        var first = mapper.readTree(
            """
            {"tipo":"PLANTA","nome":"Mandacaru florido","descricao":"","preco":12.50,"estoque":4,"possuiFlor":true,
             "imagens":[{"dados":"%s","extensao":"png","mime":"image/png","finalidade":"EDI","alt":"Mandacaru com flores","ordem":0,"principal":true}]}
            """.formatted(image)
        );
        var created = service.salvar(first, null);
        assertEquals("PLT-0001", created.get("codigo"));
        long id = ((Number) created.get("id")).longValue();
        assertEquals(
            1,
            service.buscarAdmin("PLANTA", id).get("imagens") instanceof
                java.util.List<?> list
                ? list.size()
                : 0
        );
        assertTrue(
            Files.exists(
                temp.resolve(
                    "imagens/plantas/com-flores/PLT-0001/PLT-0001-EDI.png"
                )
            )
        );
        assertFalse(Files.readString(store.getArquivo()).contains(image));
        service.excluir("PLANTA", id);
        var secondService = new CatalogService(
            new JsonFileRepository(store.getArquivo()),
            new StorageService(temp)
        );
        var second = secondService.salvar(
            mapper.readTree(
                "{\"tipo\":\"PLANTA\",\"nome\":\"Outra planta\",\"descricao\":\"\",\"preco\":1,\"estoque\":1,\"possuiFlor\":false}"
            ),
            null
        );
        assertEquals("PLT-0002", second.get("codigo"));
        assertEquals(1, service.catalog(null).size());
        var vase = secondService.salvar(
            mapper.readTree(
                "{\"tipo\":\"VASO\",\"nome\":\"Vaso de barro\",\"descricao\":\"\",\"preco\":5,\"estoque\":2,\"material\":\"barro\",\"altura\":10,\"largura\":8}"
            ),
            null
        );
        assertEquals("VAS-0001", vase.get("codigo"));
        assertNotEquals(second.get("id"), vase.get("id"));
    }

    @Test
    void itemAceitaVariasImagensComFinalidadesDiferentesENomesSequenciais() throws Exception {
        JsonFileRepository store = new JsonFileRepository(
            temp.resolve("dados/multiplas-imagens.json")
        );
        CatalogService service = new CatalogService(
            store,
            new StorageService(temp)
        );
        byte[] png;
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(
                new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB),
                "png",
                out
            );
            png = out.toByteArray();
        }
        String image = Base64.getEncoder().encodeToString(png);
        ObjectMapper mapper = new ObjectMapper();
        var request = mapper.readTree(
            """
            {"tipo":"PLANTA","nome":"Mandacaru","descricao":"","preco":12,"estoque":3,"possuiFlor":true,
             "imagens":[
              {"dados":"%s","extensao":"png","mime":"image/png","finalidade":"EDI","alt":"Foto editorial","ordem":0,"principal":true},
              {"dados":"%s","extensao":"png","mime":"image/png","finalidade":"ICO","alt":"Ícone do seletor","ordem":1,"principal":false},
             {"dados":"%s","extensao":"png","mime":"image/png","finalidade":"EDI","alt":"Outra foto editorial","ordem":2,"principal":false},
             {"dados":"%s","extensao":"png","mime":"image/png","finalidade":"CMP","alt":"Imagem para composição","ordem":3,"principal":false}]}
            """.formatted(image, image, image, image)
        );
        var created = service.salvar(request, null);
        long id = ((Number) created.get("id")).longValue();
        var images = (java.util.List<java.util.Map<String, Object>>) service
            .buscarAdmin("PLANTA", id)
            .get("imagens");
        assertEquals(4, images.size());
        assertEquals(
            1,
            images
                .stream()
                .filter(i -> "true".equals(i.get("principal")))
                .count()
        );
        assertTrue(
            images
                .stream()
                .anyMatch(i -> i.get("nomeArquivo").equals("PLT-0001-EDI.png"))
        );
        assertTrue(
            images
                .stream()
                .anyMatch(i -> i.get("nomeArquivo").equals("PLT-0001-ICO.png"))
        );
        assertTrue(
            images
                .stream()
                .anyMatch(i ->
                    i.get("nomeArquivo").equals("PLT-0001-EDI-01.png")
                )
        );
        var flower = service.flowers().get(0);
        assertTrue(
            String.valueOf(flower.get("imagemIcone")).endsWith(
                "PLT-0001-ICO.png"
            )
        );
        assertTrue(
            String.valueOf(flower.get("imagemComposicao")).endsWith(
                "PLT-0001-CMP.png"
            )
        );
    }

    @Test
    void pedidoAceitaRepetirAMesmaFlorAteOlimiteDoTamanho() throws Exception {
        JsonFileRepository store = new JsonFileRepository(
            temp.resolve("dados/buque-repetido.json")
        );
        CatalogService catalog = new CatalogService(
            store,
            new StorageService(temp)
        );
        ObjectMapper mapper = new ObjectMapper();
        var flower = catalog.salvar(
            mapper.readTree(
                "{\"tipo\":\"PLANTA\",\"nome\":\"Rosa\",\"descricao\":\"\",\"preco\":5,\"estoque\":8,\"possuiFlor\":true}"
            ),
            null
        );
        var paper = catalog.salvar(
            mapper.readTree(
                "{\"tipo\":\"PAPEL\",\"nome\":\"Kraft\",\"precoAdicional\":2}"
            ),
            null
        );
        var bow = catalog.salvar(
            mapper.readTree(
                "{\"tipo\":\"LACO\",\"material\":\"Cetim\",\"precoAdicional\":1}"
            ),
            null
        );
        var bouquet = catalog.salvar(
            mapper.readTree(
                "{\"tipo\":\"BUQUE\",\"nome\":\"Buquê base\",\"descricao\":\"\",\"preco\":30,\"estoque\":2,\"estilo\":\"Clássico\",\"papelPadraoId\":" +
                    paper.get("id") +
                    ",\"lacoPadraoId\":" +
                    bow.get("id") +
                    "}"
            ),
            null
        );
        String flowerIds =
            "[" +
            flower.get("id") +
            "," +
            flower.get("id") +
            "," +
            flower.get("id") +
            "," +
            flower.get("id") +
            "," +
            flower.get("id") +
            "]";
        var order = mapper.readTree(
            """
            {"cliente":{"nome":"Cliente","email":"cliente@example.com"},"endereco":{"cep":"60000-000","logradouro":"Rua A","numero":"10","bairro":"Centro","cidade":"Fortaleza","estado":"CE"},"metodo":"PIX","itens":[{"produtoId":%s,"quantidade":1,"personalizacao":{"size":"P","flowerIds":%s,"paperId":%s,"bowId":%s}}]}
            """.formatted(
                bouquet.get("id"),
                flowerIds,
                paper.get("id"),
                bow.get("id")
            )
        );
        new OrderService(store).criar(order);
        assertEquals(
            3,
            new JsonFileRepository(store.getArquivo())
                .ler()
                .path("plantas")
                .get(0)
                .path("estoque")
                .asInt()
        );
    }

    @Test
    void administraCoresEComposicaoComReferenciasDoCatalogo() throws Exception {
        JsonFileRepository store = new JsonFileRepository(
            temp.resolve("dados/cores-composicao.json")
        );
        CatalogService service = new CatalogService(
            store,
            new StorageService(temp)
        );
        ObjectMapper mapper = new ObjectMapper();
        var color = service.criarCor(
            mapper.readTree(
                "{\"nome\":\"Rosa\",\"codigoHexadecimal\":\"#D83B58\",\"descricao\":\"Rosa intenso\"}"
            )
        );
        long colorId = ((Number) color.get("id")).longValue();
        var paper = service.salvar(
            mapper.readTree(
                "{\"tipo\":\"PAPEL\",\"nome\":\"Kraft\",\"precoAdicional\":2,\"ativo\":true}"
            ),
            null
        );
        var bow = service.salvar(
            mapper.readTree(
                "{\"tipo\":\"LACO\",\"material\":\"Cetim\",\"precoAdicional\":1,\"ativo\":true}"
            ),
            null
        );
        var flower = service.salvar(
            mapper.readTree(
                "{\"tipo\":\"PLANTA\",\"nome\":\"Rosa vermelha\",\"descricao\":\"\",\"preco\":5,\"estoque\":10,\"possuiFlor\":true,\"corIds\":[" +
                    colorId +
                    "]}"
            ),
            null
        );
        var bouquet = service.salvar(
            mapper.readTree(
                "{\"tipo\":\"BUQUE\",\"nome\":\"Buquê romântico\",\"descricao\":\"\",\"preco\":50,\"estoque\":4,\"estilo\":\"Romântico\",\"papelPadraoId\":" +
                    paper.get("id") +
                    ",\"lacoPadraoId\":" +
                    bow.get("id") +
                    ",\"corIds\":[" +
                    colorId +
                    "],\"composicao\":[{\"produtoId\":" +
                    flower.get("id") +
                    ",\"quantidade\":5}]}"
            ),
            null
        );
        long bouquetId = ((Number) bouquet.get("id")).longValue();
        var detail = service.buscarAdmin("BUQUE", bouquetId);
        assertEquals(java.util.List.of(colorId), detail.get("corIds"));
        assertEquals(1, ((java.util.List<?>) detail.get("composicao")).size());
        assertEquals(
            "Rosa vermelha",
            (
                (java.util.Map<?, ?>) (
                    (java.util.List<?>) detail.get("composicao")
                ).get(0)
            ).get("nome")
        );
        assertEquals(
            java.util.List.of("Rosa"),
            service.flowers().get(0).get("cores")
        );
    }

    @Test
    void sequenciasPermanecemUnicasEmCadastrosConcorrentes() throws Exception {
        JsonFileRepository store = new JsonFileRepository(
            temp.resolve("dados/concorrente.json")
        );
        CatalogService service = new CatalogService(
            store,
            new StorageService(temp)
        );
        ObjectMapper mapper = new ObjectMapper();
        var pool = Executors.newFixedThreadPool(6);
        try {
            var tasks = java.util.stream.IntStream.range(0, 12)
                .<java.util.concurrent.Callable<String>>mapToObj(
                    i -> () ->
                        (String) service
                            .salvar(
                                mapper.readTree(
                                    "{\"tipo\":\"PLANTA\",\"nome\":\"Flor " +
                                        i +
                                        "\",\"descricao\":\"\",\"preco\":1,\"estoque\":2,\"possuiFlor\":true}"
                                ),
                                null
                            )
                            .get("codigo")
                )
                .toList();
            var codes = pool
                .invokeAll(tasks)
                .stream()
                .map(f -> {
                    try {
                        return f.get();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();
            assertEquals(12, codes.stream().distinct().count());
            assertTrue(codes.contains("PLT-0001"));
            assertTrue(codes.contains("PLT-0012"));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void rejeitaJsonInvalidoSemApagarArquivo() throws Exception {
        Path file = temp.resolve("estado.json");
        Files.writeString(file, "{json quebrado");
        JsonFileRepository repo = new JsonFileRepository(file);
        assertThrows(java.io.IOException.class, repo::ler);
        assertEquals("{json quebrado", Files.readString(file));
    }

    @Test
    void rejeitaImagemQueTemExtensaoMasConteudoCorrompido() throws Exception {
        StorageService storage = new StorageService(temp);
        byte[] signature = { (byte) 137, 80, 78, 71, 13, 10, 26, 10 };
        assertThrows(IllegalArgumentException.class, () ->
            storage.gravar(
                "imagens/plantas/PLT-0001",
                "PLT-0001-EDI.png",
                signature,
                "image/png"
            )
        );
    }
}
