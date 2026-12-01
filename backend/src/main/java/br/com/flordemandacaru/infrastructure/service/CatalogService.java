package br.com.flordemandacaru.infrastructure.service;

import br.com.flordemandacaru.infrastructure.data.JsonFileRepository;
import br.com.flordemandacaru.infrastructure.storage.StorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Regras e consultas do catálogo persistido em JSON. */
public final class CatalogService {

    private static final Map<String, String> COLLECTION = Map.of(
        "PLANTA",
        "plantas",
        "VASO",
        "vasos",
        "BUQUE",
        "buques",
        "ARRANJO",
        "arranjos",
        "PAPEL",
        "papeis",
        "LACO",
        "lacos"
    );
    private static final Map<String, String> PREFIX = Map.of(
        "PLANTA",
        "PLT",
        "VASO",
        "VAS",
        "BUQUE",
        "BUQ",
        "ARRANJO",
        "ARR",
        "PAPEL",
        "PAP",
        "LACO",
        "LAC"
    );
    private final JsonFileRepository store;
    private final StorageService files;

    public CatalogService(JsonFileRepository store, StorageService files) {
        this.store = store;
        this.files = files;
    }

    public List<Map<String, Object>> catalog(String filter) throws IOException {
        return allProducts(filter, false);
    }

    public List<Map<String, Object>> flowers() throws IOException {
        return allProducts(null, true);
    }

    private List<Map<String, Object>> allProducts(
        String filter,
        boolean flowersOnly
    ) throws IOException {
        return allProducts(filter, flowersOnly, false);
    }

    private List<Map<String, Object>> allProducts(
        String filter,
        boolean flowersOnly,
        boolean includeInactive
    ) throws IOException {
        ObjectNode state = store.ler();
        List<Map<String, Object>> out = new ArrayList<>();
        for (String type : List.of("PLANTA", "VASO", "BUQUE", "ARRANJO"))
            for (JsonNode p : state.path(COLLECTION.get(type))) {
                if (
                    (!includeInactive && !p.path("ativo").asBoolean(true)) ||
                    (flowersOnly &&
                        (!type.equals("PLANTA") ||
                            !p.path("possuiFlor").asBoolean()))
                ) continue;
                String name = p
                        .path("nome")
                        .asText(p.path("material").asText("")),
                    code = p.path("codigo").asText();
                if (
                    filter != null &&
                    !filter.isBlank() &&
                    !name
                        .toLowerCase(Locale.ROOT)
                        .contains(filter.toLowerCase(Locale.ROOT)) &&
                    !code.equalsIgnoreCase(filter)
                ) continue;
                long productId = p.path("id").asLong();
                Map<String, Object> item = base(p, type);
                item.put(
                    "imagem",
                    imageByPurpose(state, type, productId, "EDI")
                );
                item.put(
                    "imagemIcone",
                    imageByPurpose(state, type, productId, "ICO")
                );
                item.put(
                    "imagemComposicao",
                    imageByPurpose(state, type, productId, "CMP")
                );
                enrichColors(item, state, p);
                if (type.equals("BUQUE") || type.equals("ARRANJO")) item.put(
                    "composicao",
                    compositionList(state, p)
                );
                out.add(item);
            }
        out.sort(
            Comparator.comparing(
                x -> String.valueOf(x.get("nome")),
                String.CASE_INSENSITIVE_ORDER
            )
        );
        return out;
    }

    public Map<String, Object> ornaments() throws IOException {
        ObjectNode s = store.ler();
        return Map.of(
            "papers",
            options(s, "papeis"),
            "bows",
            options(s, "lacos"),
            "vases",
            options(s, "vasos"),
            "flowers",
            options(s, "plantas"),
            "colors",
            colorList(s)
        );
    }

    private List<Map<String, Object>> options(ObjectNode s, String key) {
        List<Map<String, Object>> o = new ArrayList<>();
        String type = Map.of(
            "plantas",
            "PLANTA",
            "vasos",
            "VASO",
            "papeis",
            "PAPEL",
            "lacos",
            "LACO"
        ).get(key);
        for (JsonNode n : s.path(key)) {
            if (!n.path("ativo").asBoolean(true)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.path("id").asLong());
            m.put("codigo", n.path("codigo").asText());
            m.put("nome", n.path("nome").asText(n.path("material").asText()));
            m.put("precoAdicional", n.path("precoAdicional").decimalValue());
            if (key.equals("vasos") || key.equals("lacos")) m.put(
                "material",
                n.path("material").asText()
            );
            enrichColors(m, s, n);
            m.put(
                "imagemIcone",
                imageByPurpose(s, type, n.path("id").asLong(), "ICO")
            );
            m.put(
                "imagemComposicao",
                imageByPurpose(s, type, n.path("id").asLong(), "CMP")
            );
            o.add(m);
        }
        return o;
    }

    public List<Map<String, Object>> bouquetSizes() throws IOException {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode n : store.ler().path("tamanhosBuque")) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.path("id").asLong());
            m.put("codigo", n.path("codigo").asText());
            m.put("quantidadeFlores", n.path("quantidadeFlores").asInt());
            m.put("posicoes", n.path("layout").size());
            m.put(
                "layoutCompleto",
                n.path("layout").size() == n.path("quantidadeFlores").asInt()
            );
            m.put("layout", JSONValues(n.path("layout")));
            out.add(m);
        }
        return out;
    }

    public List<Map<String, Object>> listarAdmin(
        String query
    ) throws IOException {
        List<Map<String, Object>> all = allProducts(query, false, true);
        ObjectNode s = store.ler();
        for (String type : List.of("PAPEL", "LACO"))
            for (JsonNode p : s.path(COLLECTION.get(type))) {
                String name = p
                        .path("nome")
                        .asText(p.path("material").asText()),
                    code = p.path("codigo").asText();
                if (
                    query != null &&
                    !query.isBlank() &&
                    !name
                        .toLowerCase(Locale.ROOT)
                        .contains(query.toLowerCase(Locale.ROOT)) &&
                    !code.equalsIgnoreCase(query)
                ) continue;
                Map<String, Object> m = base(p, type);
                m.put("imagem", editorial(s, type, p.path("id").asLong()));
                all.add(m);
            }
        return all;
    }

    public Map<String, Object> buscarAdmin(
        String type,
        long id
    ) throws IOException {
        ObjectNode s = store.ler();
        JsonNode p = find(s, type, id);
        Map<String, Object> m = base(p, type);
        m.put("imagens", imageList(s, type, id));
        m.put("corIds", longList(p.path("corIds")));
        m.put("composicao", compositionList(s, p));
        return m;
    }

    public Map<String, Object> criarCor(JsonNode input) throws IOException {
        return store.atualizar(s -> {
            String name = text(input, "nome"),
                hex = text(input, "codigoHexadecimal");
            if (
                !hex.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")
            ) throw new IllegalArgumentException(
                "A cor deve usar hexadecimal, por exemplo #C62828."
            );
            ArrayNode colors = s.withArray("cores");
            for (JsonNode c : colors)
                if (
                    c.path("nome").asText().equalsIgnoreCase(name) &&
                    c.path("codigoHexadecimal").asText().equalsIgnoreCase(hex)
                ) throw new IllegalArgumentException(
                    "Essa cor já está cadastrada."
                );
            ObjectNode color = colors.addObject();
            color.put("id", s.path("proximoId").asLong(1));
            s.put("proximoId", color.path("id").asLong() + 1);
            color.put("nome", name);
            color.put("codigoHexadecimal", hex.toUpperCase(Locale.ROOT));
            color.put("descricao", input.path("descricao").asText(""));
            return colorMap(color);
        });
    }

    public Map<String, Object> salvar(
        JsonNode input,
        Long id
    ) throws IOException {
        String type = text(input, "tipo").toUpperCase(Locale.ROOT);
        if (!COLLECTION.containsKey(type)) throw new IllegalArgumentException(
            "Tipo de item inválido."
        );
        List<Path> created = new ArrayList<>();
        try {
            return store.atualizar(s -> {
                ArrayNode rows = s.withArray(COLLECTION.get(type));
                ObjectNode item = null;
                if (id != null) {
                    for (JsonNode n : rows)
                        if (n.path("id").asLong() == id) {
                            if (
                                !n.path("tipo").asText().equals(type)
                            ) throw new IllegalArgumentException(
                                "Tipo incompatível com o item."
                            );
                            item = (ObjectNode) n;
                            break;
                        }
                    if (item == null) throw new IllegalArgumentException(
                        "Item não encontrado."
                    );
                } else {
                    item = s.objectNode();
                    item.put("id", s.path("proximoId").asLong(1));
                    s.put("proximoId", item.path("id").asLong() + 1);
                    long next = s
                        .path("sequencias")
                        .path(PREFIX.get(type))
                        .asLong(1);
                    item.put(
                        "codigo",
                        String.format(
                            Locale.ROOT,
                            "%s-%04d",
                            PREFIX.get(type),
                            next
                        )
                    );
                    s.with("sequencias").put(PREFIX.get(type), next + 1);
                    item.put("tipo", type);
                    rows.add(item);
                }
                applyFields(item, input, type, s);
                persistImages(s, item, input, type, created);
                return base(item, type);
            });
        } catch (IOException | RuntimeException e) {
            removeCreated(created);
            throw e;
        }
    }

    private void applyFields(
        ObjectNode item,
        JsonNode d,
        String type,
        ObjectNode state
    ) {
        if (type.equals("PAPEL")) {
            item.put("nome", text(d, "nome"));
            item.put("precoAdicional", money(d, "precoAdicional"));
        } else if (type.equals("LACO")) {
            item.put("material", text(d, "material"));
            item.put("nome", text(d, "material"));
            item.put("precoAdicional", money(d, "precoAdicional"));
        } else {
            item.put("nome", text(d, "nome"));
            item.put("descricao", d.path("descricao").asText(""));
            item.put("preco", money(d, "preco"));
            item.put("estoque", nonnegative(d, "estoque", 0));
            if (type.equals("PLANTA")) {
                for (String k : List.of(
                    "nomeCientifico",
                    "necessidadeAgua",
                    "luminosidade",
                    "cuidados",
                    "tipoPlanta",
                    "epocaFloracao",
                    "tipoFolhagem"
                ))
                    if (d.has(k)) item.set(k, d.get(k));
                item.put("possuiFlor", d.path("possuiFlor").asBoolean(false));
                if (!item.path("possuiFlor").asBoolean()) item.putNull(
                    "epocaFloracao"
                );
            }
            if (type.equals("VASO")) {
                String material = text(d, "material");
                BigDecimal height = money(d, "altura"),
                    width = money(d, "largura");
                if (
                    height.signum() == 0 || width.signum() == 0
                ) throw new IllegalArgumentException(
                    "Altura e largura do vaso devem ser positivas."
                );
                item.put("material", material);
                item.put("altura", height);
                item.put("largura", width);
            }
            if (type.equals("BUQUE")) {
                item.put("estilo", text(d, "estilo"));
                long paper = positiveId(d, "papelPadraoId"),
                    bow = positiveId(d, "lacoPadraoId");
                findOption(state, "papeis", paper);
                findOption(state, "lacos", bow);
                item.put("papelPadraoId", paper);
                item.put("lacoPadraoId", bow);
            }
            if (type.equals("ARRANJO")) {
                item.put("estilo", text(d, "estilo"));
                item.put("tamanho", text(d, "tamanho"));
                if (d.hasNonNull("vasoPadraoId")) {
                    long vase = positiveId(d, "vasoPadraoId");
                    findById(state.path("vasos"), vase);
                    item.put("vasoPadraoId", vase);
                } else item.putNull("vasoPadraoId");
            }
        }
        item.put("ativo", d.path("ativo").asBoolean(true));
        if (d.has("corIds")) applyColorIds(item, d, state, type);
        if (
            (type.equals("BUQUE") || type.equals("ARRANJO")) &&
            d.has("composicao")
        ) applyComposition(item, d.path("composicao"), state);
    }

    private void applyColorIds(
        ObjectNode item,
        JsonNode d,
        ObjectNode state,
        String type
    ) {
        ArrayNode ids = item.putArray("corIds");
        Set<Long> unique = new HashSet<>();
        JsonNode selected = d.path("corIds");
        if (!selected.isArray()) throw new IllegalArgumentException(
            "A lista de cores é inválida."
        );
        for (JsonNode idNode : selected) {
            long id = idNode.asLong(0);
            if (id <= 0 || !unique.add(id)) throw new IllegalArgumentException(
                "Selecione cores válidas sem duplicação."
            );
            findById(state.path("cores"), id);
            ids.add(id);
        }
    }

    private void applyComposition(
        ObjectNode item,
        JsonNode selected,
        ObjectNode state
    ) {
        if (!selected.isArray()) throw new IllegalArgumentException(
            "A composição precisa ser uma lista de flores."
        );
        ArrayNode composition = item.putArray("composicao");
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (JsonNode row : selected) {
            long flowerId = row.path("produtoId").asLong(0);
            int quantity = row.path("quantidade").asInt(0);
            if (
                flowerId <= 0 || quantity <= 0
            ) throw new IllegalArgumentException(
                "Selecione uma planta e informe quantidade maior que zero."
            );
            quantities.merge(flowerId, quantity, Integer::sum);
        }
        for (var entry : quantities.entrySet()) {
            JsonNode flower = findById(state.path("plantas"), entry.getKey());
            if (
                !flower.path("ativo").asBoolean(true)
            ) throw new IllegalArgumentException(
                "A planta selecionada está indisponível."
            );
            ObjectNode component = composition.addObject();
            component.put("produtoId", entry.getKey());
            component.put("quantidade", entry.getValue());
        }
    }

    private List<Long> longList(JsonNode values) {
        List<Long> out = new ArrayList<>();
        if (values.isArray()) for (JsonNode v : values) out.add(v.asLong());
        return out;
    }

    private List<Map<String, Object>> compositionList(
        ObjectNode state,
        JsonNode product
    ) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode component : product.path("composicao")) {
            JsonNode flower = null;
            for (JsonNode candidate : state.path("plantas"))
                if (
                    candidate.path("id").asLong() ==
                    component.path("produtoId").asLong()
                ) {
                    flower = candidate;
                    break;
                }
            if (flower != null) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("produtoId", flower.path("id").asLong());
                row.put("codigo", flower.path("codigo").asText());
                row.put("nome", flower.path("nome").asText());
                row.put("quantidade", component.path("quantidade").asInt());
                out.add(row);
            }
        }
        return out;
    }

    private void enrichColors(
        Map<String, Object> item,
        ObjectNode state,
        JsonNode product
    ) {
        List<Map<String, Object>> palette = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Long id : longList(product.path("corIds")))
            for (JsonNode color : state.path("cores"))
                if (color.path("id").asLong() == id) {
                    Map<String, Object> value = colorMap(color);
                    palette.add(value);
                    names.add((String) value.get("nome"));
                    break;
                }
        item.remove("corIds");
        item.put("cores", names);
        item.put("coresDetalhe", palette);
        item.put(
            "corHex",
            palette.isEmpty() ? null : palette.get(0).get("codigoHexadecimal")
        );
    }

    private List<Map<String, Object>> colorList(ObjectNode state) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode color : state.path("cores")) out.add(colorMap(color));
        return out;
    }

    private Map<String, Object> colorMap(JsonNode color) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", color.path("id").asLong());
        out.put("nome", color.path("nome").asText());
        out.put("codigoHexadecimal", color.path("codigoHexadecimal").asText());
        out.put("descricao", color.path("descricao").asText(""));
        return out;
    }

    private void persistImages(
        ObjectNode state,
        ObjectNode item,
        JsonNode input,
        String type,
        List<Path> created
    ) {
        JsonNode uploads = input.path("imagens");
        if (!uploads.isArray() || uploads.isEmpty()) return;
        String code = item.path("codigo").asText();
        String category = Map.of(
            "PLANTA",
            "plantas",
            "VASO",
            "vasos",
            "BUQUE",
            "buques",
            "ARRANJO",
            "arranjos",
            "PAPEL",
            "papeis",
            "LACO",
            "lacos"
        ).get(type);
        String folder =
            "imagens/" +
            category +
            (type.equals("PLANTA")
                ? item.path("possuiFlor").asBoolean()
                    ? "/com-flores"
                    : "/sem-flores"
                : "") +
            "/" +
            code;
        ArrayNode images = state.withArray("imagens");
        for (JsonNode upload : uploads) {
            String purpose = text(upload, "finalidade").toUpperCase(
                Locale.ROOT
            );
            if (
                !Set.of("ICO", "CMP", "EDI", "GAL").contains(purpose)
            ) throw new IllegalArgumentException(
                "Finalidade de imagem inválida."
            );
            String alt = text(upload, "alt");
            if (alt.length() > 255) throw new IllegalArgumentException(
                "Texto alternativo excede 255 caracteres."
            );
            byte[] data;
            try {
                data = Base64.getDecoder().decode(text(upload, "dados"));
            } catch (Exception e) {
                throw new IllegalArgumentException(
                    "Conteúdo Base64 de imagem inválido."
                );
            }
            long count = 0,
                max = 0;
            String sequencePrefix = code + "-" + purpose + "-";
            for (JsonNode im : images)
                if (
                    im.path("tipoDono").asText().equals(type) &&
                    im.path("donoId").asLong() == item.path("id").asLong() &&
                    im.path("finalidade").asText().equals(purpose)
                ) {
                    count++;
                    String c = im.path("codigo").asText();
                    if (c.startsWith(sequencePrefix)) try {
                        max = Math.max(
                            max,
                            Long.parseLong(c.substring(sequencePrefix.length()))
                        );
                    } catch (NumberFormatException ignored) {}
                }
            long nextImageNumber = count == 0 ? 0 : max > 0 ? max + 1 : 1;
            String imageCode =
                code +
                "-" +
                purpose +
                (nextImageNumber == 0
                    ? ""
                    : "-" +
                      String.format(Locale.ROOT, "%02d", nextImageNumber));
            String filename =
                imageCode +
                "." +
                text(upload, "extensao").toLowerCase(Locale.ROOT);
            try {
                created.add(
                    files.gravar(
                        folder,
                        filename,
                        data,
                        upload.path("mime").asText("")
                    )
                );
            } catch (IOException e) {
                throw new IllegalStateException("Falha ao gravar a imagem.", e);
            }
            boolean primary = upload.path("principal").asBoolean(false);
            if (primary) for (JsonNode im : images)
                if (
                    im.path("tipoDono").asText().equals(type) &&
                    im.path("donoId").asLong() == item.path("id").asLong()
                ) ((ObjectNode) im).put("principal", false);
            ObjectNode meta = images.addObject();
            meta.put("id", state.path("proximoId").asLong());
            state.put("proximoId", state.path("proximoId").asLong() + 1);
            meta.put("codigo", imageCode);
            meta.put("tipoDono", type);
            meta.put("donoId", item.path("id").asLong());
            meta.put("nomeArquivo", filename);
            meta.put("caminho", folder);
            meta.put("finalidade", purpose);
            meta.put("descricao", alt);
            meta.put("principal", primary);
            meta.put("ordem", upload.path("ordem").asInt(0));
        }
    }

    public void excluir(String type, long id) throws IOException {
        ObjectNode state = store.ler();
        find(state, type, id);
        if (
            (type.equals("PAPEL") &&
                references(state, "buques", "papelPadraoId", id)) ||
            (type.equals("LACO") &&
                references(state, "buques", "lacoPadraoId", id)) ||
            (type.equals("VASO") &&
                references(state, "arranjos", "vasoPadraoId", id))
        ) throw new IllegalArgumentException(
            "O item está associado a outro item do catálogo e não pode ser removido."
        );
        Map<Path, Path> staged = new LinkedHashMap<>();
        try {
            for (JsonNode im : state.path("imagens"))
                if (
                    im.path("tipoDono").asText().equals(type) &&
                    im.path("donoId").asLong() == id
                ) {
                    Path folder = files.resolver(im.path("caminho").asText());
                    String name = im.path("nomeArquivo").asText();
                    if (
                        !name.matches(
                            "[A-Z]{3}-\\d{4,}-(ICO|CMP|EDI|GAL)(-\\d{2,})?\\.(?i:webp|png|jpe?g)"
                        )
                    ) throw new IllegalStateException(
                        "Metadado de nome de imagem inválido."
                    );
                    Path source = folder.resolve(name).normalize();
                    if (
                        !source.startsWith(folder)
                    ) throw new IllegalStateException(
                        "Referência de arquivo inválida."
                    );
                    if (Files.exists(source)) {
                        Path backup = source.resolveSibling(
                            "." +
                                source.getFileName() +
                                "." +
                                UUID.randomUUID() +
                                ".delete"
                        );
                        Files.move(source, backup);
                        staged.put(source, backup);
                    }
                }
        } catch (Exception e) {
            restore(staged);
            if (e instanceof IOException io) throw io;
            if (e instanceof RuntimeException re) throw re;
            throw new IOException(e);
        }
        try {
            store.atualizar(s -> {
                ArrayNode rows = s.withArray(COLLECTION.get(type));
                for (int i = 0; i < rows.size(); i++) if (
                    rows.get(i).path("id").asLong() == id
                ) {
                    rows.remove(i);
                    break;
                }
                ArrayNode images = s.withArray("imagens");
                for (int i = images.size() - 1; i >= 0; i--) if (
                    images.get(i).path("tipoDono").asText().equals(type) &&
                    images.get(i).path("donoId").asLong() == id
                ) images.remove(i);
                return null;
            });
        } catch (IOException | RuntimeException e) {
            restore(staged);
            throw e;
        }
        for (Path backup : staged.values())
            try {
                Files.deleteIfExists(backup);
            } catch (IOException e) {
                System.err.println(
                    "Não foi possível limpar arquivo de imagem excluído: " +
                        backup +
                        " (" +
                        e.getMessage() +
                        ")"
                );
            }
    }

    private void restore(Map<Path, Path> staged) {
        for (var entry : staged.entrySet())
            try {
                if (Files.exists(entry.getValue())) Files.move(
                    entry.getValue(),
                    entry.getKey(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
            } catch (IOException e) {
                System.err.println(
                    "Falha ao restaurar imagem após erro: " +
                        entry.getKey() +
                        " (" +
                        e.getMessage() +
                        ")"
                );
            }
    }

    private boolean references(
        ObjectNode state,
        String collection,
        String key,
        long id
    ) {
        for (JsonNode n : state.path(collection))
            if (n.path(key).asLong() == id) return true;
        return false;
    }

    public Map<String, Object> findProduct(ObjectNode s, long id) {
        for (String type : List.of("PLANTA", "VASO", "BUQUE", "ARRANJO"))
            for (JsonNode n : s.path(COLLECTION.get(type)))
                if (n.path("id").asLong() == id) return base(n, type);
        return null;
    }

    public List<Map<String, Object>> imageList(
        ObjectNode s,
        String type,
        long id
    ) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode n : s.path("imagens"))
            if (
                n.path("tipoDono").asText().equals(type) &&
                n.path("donoId").asLong() == id
            ) {
                Map<String, Object> m = new LinkedHashMap<>();
                n.fields().forEachRemaining(e ->
                    m.put(
                        e.getKey(),
                        e.getValue().isValueNode()
                            ? e.getValue().asText()
                            : null
                    )
                );
                m.put(
                    "url",
                    publicImage(
                        n.path("caminho").asText() +
                            "/" +
                            n.path("nomeArquivo").asText()
                    )
                );
                out.add(m);
            }
        return out;
    }

    public String publicImage(String relative) {
        String port = System.getenv().getOrDefault("API_PORT", "8800");
        return (
            System.getenv().getOrDefault(
                "API_PUBLIC_URL",
                "http://localhost:" + port + "/api"
            ) +
            "/images/" +
            relative
        );
    }

    private String editorial(ObjectNode s, String type, long id) {
        for (JsonNode n : s.path("imagens"))
            if (
                n.path("tipoDono").asText().equals(type) &&
                n.path("donoId").asLong() == id &&
                n.path("finalidade").asText().equals("EDI")
            ) return publicImage(
                n.path("caminho").asText() +
                    "/" +
                    n.path("nomeArquivo").asText()
            );
        return null;
    }

    private String imageByPurpose(
        ObjectNode s,
        String type,
        long id,
        String purpose
    ) {
        JsonNode chosen = null;
        for (JsonNode n : s.path("imagens"))
            if (
                n.path("tipoDono").asText().equals(type) &&
                n.path("donoId").asLong() == id &&
                n.path("finalidade").asText().equals(purpose) &&
                (chosen == null ||
                    n.path("ordem").asInt() < chosen.path("ordem").asInt())
            ) chosen = n;
        return chosen == null
            ? null
            : publicImage(
                  chosen.path("caminho").asText() +
                      "/" +
                      chosen.path("nomeArquivo").asText()
              );
    }

    private JsonNode find(ObjectNode s, String type, long id) {
        String col = COLLECTION.get(type);
        if (col == null) throw new IllegalArgumentException(
            "Tipo de item inválido."
        );
        for (JsonNode n : s.path(col))
            if (n.path("id").asLong() == id) return n;
        throw new IllegalArgumentException("Item não encontrado.");
    }

    private Map<String, Object> base(JsonNode p, String type) {
        Map<String, Object> m = new LinkedHashMap<>();
        p.fields().forEachRemaining(e -> {
            if (!e.getKey().equals("imagens")) m.put(
                e.getKey(),
                e.getValue().isValueNode()
                    ? value(e.getValue())
                    : JSONValues(e.getValue())
            );
        });
        m.put("tipo", type);
        if (!m.containsKey("nome")) m.put("nome", p.path("material").asText());
        return m;
    }

    private Object value(JsonNode n) {
        if (n.isNumber()) return n.numberValue();
        if (n.isBoolean()) return n.booleanValue();
        return n.isNull() ? null : n.asText();
    }

    private Object JSONValues(JsonNode n) {
        if (n.isArray()) {
            List<Object> values = new ArrayList<>();
            for (JsonNode x : n) values.add(JSONValues(x));
            return values;
        }
        if (n.isObject()) {
            Map<String, Object> values = new LinkedHashMap<>();
            n.fields().forEachRemaining(e ->
                values.put(e.getKey(), JSONValues(e.getValue()))
            );
            return values;
        }
        return value(n);
    }

    private String text(JsonNode n, String k) {
        String v = n.path(k).asText("").trim();
        if (v.isEmpty()) throw new IllegalArgumentException(
            "Campo obrigatório: " + k
        );
        return v;
    }

    private long positiveId(JsonNode n, String key) {
        long id = n.path(key).asLong(0);
        if (id <= 0) throw new IllegalArgumentException(
            "Selecione uma opção válida para " + key + "."
        );
        return id;
    }

    private JsonNode findOption(ObjectNode s, String key, long id) {
        return findById(s.path(key), id);
    }

    private JsonNode findById(JsonNode rows, long id) {
        for (JsonNode n : rows)
            if (
                n.path("id").asLong() == id && n.path("ativo").asBoolean(true)
            ) return n;
        throw new IllegalArgumentException(
            "A opção vinculada não está disponível."
        );
    }

    private BigDecimal money(JsonNode n, String k) {
        try {
            BigDecimal x = new BigDecimal(n.path(k).asText());
            if (x.signum() < 0) throw new Exception();
            return x.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                "Valor monetário inválido: " + k
            );
        }
    }

    private int nonnegative(JsonNode n, String k, int d) {
        int x = n.path(k).asInt(d);
        if (x < 0) throw new IllegalArgumentException("Valor inválido: " + k);
        return x;
    }

    private void removeCreated(List<Path> paths) {
        for (Path p : paths)
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {}
    }
}
