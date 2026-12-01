package br.com.flordemandacaru.infrastructure.service;

import br.com.flordemandacaru.infrastructure.data.JsonFileRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Finalização e consulta de pedidos persistidos no arquivo JSON. */
public final class OrderService {

    private static final Set<String> METHODS = Set.of(
        "PIX",
        "CARTAO_CREDITO",
        "CARTAO_DEBITO",
        "DINHEIRO"
    );
    private final JsonFileRepository store;

    public OrderService(JsonFileRepository store) {
        this.store = store;
    }

    public Map<String, Object> criar(JsonNode body) throws IOException {
        JsonNode client = body.path("cliente"),
            address = body.path("endereco"),
            lines = body.path("itens");
        String name = required(client, "nome"),
            email = required(client, "email").toLowerCase(Locale.ROOT);
        required(address, "cep");
        required(address, "logradouro");
        required(address, "numero");
        required(address, "bairro");
        required(address, "cidade");
        String uf = required(address, "estado").toUpperCase(Locale.ROOT);
        if (uf.length() != 2) throw new IllegalArgumentException(
            "Informe uma UF válida."
        );
        if (
            !lines.isArray() || lines.isEmpty()
        ) throw new IllegalArgumentException(
            "O pedido precisa ter ao menos um item."
        );
        String method = body.path("metodo").asText("");
        if (!METHODS.contains(method)) throw new IllegalArgumentException(
            "Método de pagamento inválido."
        );
        return store.atualizar(s -> {
            long customerId = 0;
            for (JsonNode c : s.path("clientes"))
                if (c.path("email").asText().equalsIgnoreCase(email)) {
                    customerId = c.path("id").asLong();
                    break;
                }
            if (customerId == 0) {
                ObjectNode c = s.withArray("clientes").addObject();
                customerId = nextId(s);
                c.put("id", customerId);
                c.put("nome", name);
                c.put("email", email);
                c.put("telefone", client.path("telefone").asText(""));
            }
            List<Map<String, Object>> snapshots = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            List<Long> stockIds = new ArrayList<>();
            List<Integer> stockUse = new ArrayList<>();
            for (JsonNode input : lines) {
                long productId = input.path("produtoId").asLong(0);
                int qty = input.path("quantidade").asInt(0);
                if (
                    productId <= 0 || qty <= 0
                ) throw new IllegalArgumentException(
                    "Produto ou quantidade inválida."
                );
                JsonNode product = findProduct(s, productId);
                if (
                    !product.path("ativo").asBoolean(true)
                ) throw new IllegalArgumentException(
                    "Um dos produtos não está disponível."
                );
                if (
                    product.path("estoque").asInt() < qty
                ) throw new IllegalArgumentException(
                    "Estoque insuficiente para " +
                        product.path("nome").asText() +
                        "."
                );
                BigDecimal price = product.path("preco").decimalValue();
                Map<String, Object> snapshot = new LinkedHashMap<>();
                snapshot.put("produtoId", productId);
                snapshot.put("codigo", product.path("codigo").asText());
                snapshot.put("nome", product.path("nome").asText());
                snapshot.put("tipo", product.path("tipo").asText());
                snapshot.put("quantidade", qty);
                JsonNode custom = input.path("personalizacao");
                if (!custom.isMissingNode() && !custom.isNull()) {
                    if (
                        !product.path("tipo").asText().equals("BUQUE")
                    ) throw new IllegalArgumentException(
                        "Personalização de flores só pode ser aplicada a buquês."
                    );
                    String size = required(custom, "size");
                    JsonNode sizeRow = null;
                    for (JsonNode x : s.path("tamanhosBuque"))
                        if (x.path("codigo").asText().equals(size)) {
                            sizeRow = x;
                            break;
                        }
                    if (sizeRow == null) throw new IllegalArgumentException(
                        "Tamanho de buquê inválido."
                    );
                    int expected = sizeRow.path("quantidadeFlores").asInt();
                    JsonNode flowerIds = custom.path("flowerIds");
                    if (
                        !flowerIds.isArray() || flowerIds.size() != expected
                    ) throw new IllegalArgumentException(
                        "Selecione exatamente " + expected + " flores."
                    );
                    long paperId = custom.path("paperId").asLong(0),
                        bowId = custom.path("bowId").asLong(0);
                    JsonNode paper = findOption(s, "papeis", paperId),
                        bow = findOption(s, "lacos", bowId);
                    price = price
                        .add(paper.path("precoAdicional").decimalValue())
                        .add(bow.path("precoAdicional").decimalValue());
                    snapshot.put(
                        "personalizacao",
                        Map.of(
                            "tamanho",
                            size,
                            "flores",
                            custom.path("flowers").isArray()
                                ? strings(custom.path("flowers"))
                                : List.of(),
                            "papel",
                            paper.path("nome").asText(),
                            "laco",
                            bow.path("nome").asText()
                        )
                    );
                    for (JsonNode flowerId : flowerIds) {
                        JsonNode flower = findProduct(s, flowerId.asLong());
                        if (
                            !flower.path("tipo").asText().equals("PLANTA") ||
                            !flower.path("possuiFlor").asBoolean() ||
                            !flower.path("ativo").asBoolean(true)
                        ) throw new IllegalArgumentException(
                            "Uma flor selecionada não está disponível."
                        );
                        stockIds.add(flower.path("id").asLong());
                        stockUse.add(qty);
                    }
                }
                snapshot.put("precoUnitario", price);
                snapshot.put(
                    "subtotal",
                    price.multiply(BigDecimal.valueOf(qty))
                );
                total = total.add(price.multiply(BigDecimal.valueOf(qty)));
                snapshots.add(snapshot);
                stockIds.add(productId);
                stockUse.add(qty);
            }
            Map<Long, Integer> stockTotals = new HashMap<>();
            for (int i = 0; i < stockIds.size(); i++) stockTotals.merge(
                stockIds.get(i),
                stockUse.get(i),
                Integer::sum
            );
            for (var entry : stockTotals.entrySet()) {
                JsonNode product = findProduct(s, entry.getKey());
                if (
                    product.path("estoque").asInt() < entry.getValue()
                ) throw new IllegalArgumentException(
                    "Estoque insuficiente para " +
                        product.path("nome").asText() +
                        "."
                );
            }
            for (var entry : stockTotals.entrySet()) {
                ObjectNode product = (ObjectNode) findProduct(
                    s,
                    entry.getKey()
                );
                product.put(
                    "estoque",
                    product.path("estoque").asInt() - entry.getValue()
                );
            }
            long orderId = nextId(s);
            ObjectNode order = s.withArray("pedidos").addObject();
            order.put("id", orderId);
            order.put("clienteId", customerId);
            order.put("email", email);
            order.put("data", LocalDateTime.now().toString());
            order.put("status", "AGUARDANDO_PAGAMENTO");
            order.put("total", total);
            order.set("endereco", address.deepCopy());
            order.set("itens", toJsonArray(snapshots));
            long paymentId = nextId(s);
            ObjectNode payment = s.withArray("pagamentos").addObject();
            payment.put("id", paymentId);
            payment.put("pedidoId", orderId);
            payment.put("metodo", method);
            payment.put("valor", total);
            payment.put("status", "PENDENTE");
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", orderId);
            result.put("status", "AGUARDANDO_PAGAMENTO");
            result.put("total", total);
            return result;
        });
    }

    public Map<String, Object> consultar(
        String rawId,
        String email
    ) throws IOException {
        long id;
        try {
            id = Long.parseLong(rawId);
        } catch (NumberFormatException e) {
            throw new OrderNotFound();
        }
        if (email == null || email.isBlank()) throw new OrderNotFound();
        for (JsonNode n : store.ler().path("pedidos"))
            if (
                n.path("id").asLong() == id &&
                n.path("email").asText().equalsIgnoreCase(email)
            ) {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("id", n.path("id").asLong());
                out.put("data", n.path("data").asText());
                out.put("status", n.path("status").asText());
                out.put("total", n.path("total").decimalValue());
                out.put("endereco", toMap(n.path("endereco")));
                List<Map<String, Object>> items = new ArrayList<>();
                for (JsonNode line : n.path("itens")) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("nome", line.path("nome").asText());
                    m.put("quantidade", line.path("quantidade").asInt());
                    m.put("subtotal", line.path("subtotal").decimalValue());
                    if (line.has("personalizacao")) m.put(
                        "personalizacao",
                        toMap(line.path("personalizacao"))
                    );
                    items.add(m);
                }
                out.put("itens", items);
                return out;
            }
        throw new OrderNotFound();
    }

    private JsonNode findProduct(ObjectNode s, long id) {
        for (String key : List.of("plantas", "vasos", "buques", "arranjos"))
            for (JsonNode p : s.path(key))
                if (p.path("id").asLong() == id) return p;
        throw new IllegalArgumentException(
            "Um dos produtos não está disponível."
        );
    }

    private JsonNode findOption(ObjectNode s, String key, long id) {
        for (JsonNode p : s.path(key))
            if (
                p.path("id").asLong() == id && p.path("ativo").asBoolean(true)
            ) return p;
        throw new IllegalArgumentException(
            "Uma opção de acabamento não está disponível."
        );
    }

    private long nextId(ObjectNode s) {
        long id = s.path("proximoId").asLong(1);
        s.put("proximoId", id + 1);
        return id;
    }

    private String required(JsonNode n, String key) {
        String s = n.path(key).asText("").trim();
        if (s.isEmpty()) throw new IllegalArgumentException(
            "O campo " + key + " é obrigatório."
        );
        return s;
    }

    private List<String> strings(JsonNode n) {
        List<String> l = new ArrayList<>();
        for (JsonNode x : n) l.add(x.asText());
        return l;
    }

    private ArrayNode toJsonArray(List<Map<String, Object>> maps) {
        ArrayNode a =
            com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        maps.forEach(m -> a.add(mapper.valueToTree(m)));
        return a;
    }

    private Map<String, Object> toMap(JsonNode n) {
        Map<String, Object> m = new LinkedHashMap<>();
        n.fields().forEachRemaining(e ->
            m.put(
                e.getKey(),
                e.getValue().isNumber()
                    ? e.getValue().numberValue()
                    : e.getValue().asText()
            )
        );
        return m;
    }

    public static final class OrderNotFound extends RuntimeException {

        private static final long serialVersionUID = 1L;
    }
}
