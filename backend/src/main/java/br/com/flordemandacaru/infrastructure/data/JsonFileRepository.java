package br.com.flordemandacaru.infrastructure.data;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;

/** Repositório JSON com atualização atômica do estado persistido. */
public final class JsonFileRepository {

    private static final ObjectMapper JSON = new ObjectMapper().enable(
        SerializationFeature.INDENT_OUTPUT
    );
    private static final ConcurrentMap<Path, ReentrantLock> LOCKS =
        new ConcurrentHashMap<>();
    private final Path arquivo;
    private final ReentrantLock lock;

    public JsonFileRepository() {
        this(defaultPath());
    }

    public JsonFileRepository(Path arquivo) {
        this.arquivo = arquivo.toAbsolutePath().normalize();
        this.lock = LOCKS.computeIfAbsent(this.arquivo, k ->
            new ReentrantLock()
        );
    }

    private static Path defaultPath() {
        String configured = System.getenv("DATA_DIR");
        if (configured != null && !configured.isBlank()) return Path.of(
            configured
        ).resolve("estado.json");
        Path cwd = Path.of("").toAbsolutePath().normalize();
        return (
            cwd.getFileName() != null &&
            cwd.getFileName().toString().equalsIgnoreCase("backend")
                ? cwd.resolve("dados")
                : cwd.resolve("backend/dados")
        ).resolve("estado.json");
    }

    public Path getArquivo() {
        return arquivo;
    }

    public ObjectNode ler() throws IOException {
        lock.lock();
        Path bloqueio = arquivo.resolveSibling(arquivo.getFileName() + ".lock");
        try {
            Files.createDirectories(arquivo.getParent());
            try (
                FileChannel channel = FileChannel.open(
                    bloqueio,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE
                );
                FileLock ignored = channel.lock()
            ) {
                return lerOuInicializar();
            }
        } finally {
            lock.unlock();
        }
    }

    public <T> T atualizar(
        Function<ObjectNode, T> alteracao
    ) throws IOException {
        lock.lock();
        Path bloqueio = arquivo.resolveSibling(arquivo.getFileName() + ".lock");
        try {
            Files.createDirectories(arquivo.getParent());
            try (
                FileChannel channel = FileChannel.open(
                    bloqueio,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE
                );
                FileLock ignored = channel.lock()
            ) {
                ObjectNode estado = lerOuInicializar();
                T resultado = alteracao.apply(estado);
                gravarAtomico(estado);
                return resultado;
            }
        } finally {
            lock.unlock();
        }
    }

    private ObjectNode lerOuInicializar() throws IOException {
        Files.createDirectories(arquivo.getParent());
        if (!Files.exists(arquivo) || Files.size(arquivo) == 0) {
            ObjectNode inicial = inicial();
            gravarAtomico(inicial);
            return inicial;
        }
        try {
            var node = JSON.readTree(arquivo.toFile());
            if (node == null || !node.isObject()) throw new IOException(
                "O arquivo de persistência JSON não contém um objeto raiz."
            );
            ObjectNode estado = (ObjectNode) node;
            garantirEstrutura(estado);
            return estado;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IOException(
                "O arquivo " +
                    arquivo +
                    " contém JSON inválido. Preserve uma cópia antes de corrigi-lo.",
                e
            );
        }
    }

    private ObjectNode inicial() {
        ObjectNode root = JSON.createObjectNode();
        for (String key : new String[] {
            "plantas",
            "vasos",
            "buques",
            "arranjos",
            "papeis",
            "lacos",
            "cores",
            "imagens",
            "clientes",
            "carrinhos",
            "pedidos",
            "pagamentos",
        })
            root.set(key, JSON.createArrayNode());
        root.put("proximoId", 1L);
        ObjectNode sequences = root.putObject("sequencias");
        for (String prefix : new String[] {
            "PLT",
            "VAS",
            "BUQ",
            "ARR",
            "PAP",
            "LAC",
        })
            sequences.put(prefix, 1L);
        ArrayNode sizes = root.putArray("tamanhosBuque");
        Map<String, int[][]> layouts = Map.of(
            "PP",
            new int[][] { { 1, 1, 1 } },
            "P",
            new int[][] {
                { 1, 2, 2 },
                { 2, 2, 1 },
                { 3, 2, 3 },
                { 4, 1, 2 },
                { 5, 3, 2 },
            },
            "M",
            new int[][] {
                { 1, 3, 3 },
                { 2, 2, 3 },
                { 3, 3, 2 },
                { 4, 3, 4 },
                { 5, 4, 3 },
                { 6, 2, 2 },
                { 7, 2, 4 },
            },
            "G",
            new int[][] {
                { 1, 2, 3 },
                { 2, 2, 2 },
                { 3, 2, 4 },
                { 4, 1, 3 },
                { 5, 3, 3 },
                { 6, 1, 2 },
                { 7, 1, 4 },
                { 8, 3, 2 },
                { 9, 3, 4 },
                { 10, 2, 1 },
                { 11, 2, 5 },
                { 12, 1, 1 },
                { 13, 1, 5 },
                { 14, 3, 1 },
                { 15, 3, 5 },
            },
            "GG",
            new int[][] {
                { 1, 2, 3 },
                { 2, 2, 2 },
                { 3, 2, 4 },
                { 4, 3, 3 },
                { 5, 3, 2 },
                { 6, 3, 4 },
                { 7, 1, 3 },
                { 8, 4, 3 },
                { 9, 1, 2 },
                { 10, 1, 4 },
                { 11, 4, 2 },
                { 12, 4, 4 },
                { 13, 2, 1 },
                { 14, 2, 5 },
                { 15, 3, 1 },
                { 16, 3, 5 },
                { 17, 1, 1 },
                { 18, 1, 5 },
                { 19, 4, 1 },
                { 20, 4, 5 },
            }
        );
        for (String code : new String[] { "PP", "P", "M", "G", "GG" }) {
            int[][] coords = layouts.get(code);
            ObjectNode size = sizes.addObject();
            size.put("codigo", code);
            size.put("quantidadeFlores", coords.length);
            ArrayNode layout = size.putArray("layout");
            for (int[] c : coords) {
                ObjectNode pos = layout.addObject();
                pos.put("id", c[0]);
                pos.put("ordemSelecao", c[0]);
                pos.put("linha", c[1]);
                pos.put("coluna", c[2]);
            }
        }
        return root;
    }

    private void garantirEstrutura(ObjectNode root) {
        for (String key : new String[] {
            "plantas",
            "vasos",
            "buques",
            "arranjos",
            "papeis",
            "lacos",
            "cores",
            "imagens",
            "clientes",
            "carrinhos",
            "pedidos",
            "pagamentos",
            "tamanhosBuque",
        })
            if (!root.path(key).isArray()) root.set(
                key,
                JSON.createArrayNode()
            );
        if (!root.path("sequencias").isObject()) root.set(
            "sequencias",
            JSON.createObjectNode()
        );
        if (!root.has("proximoId")) root.put("proximoId", 1L);
        for (String prefix : new String[] {
            "PLT",
            "VAS",
            "BUQ",
            "ARR",
            "PAP",
            "LAC",
        })
            if (!root.path("sequencias").has(prefix)) root.with(
                "sequencias"
            ).put(prefix, 1L);
    }

    private void gravarAtomico(ObjectNode estado) throws IOException {
        Path temp = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        JSON.writeValue(temp.toFile(), estado);
        try {
            Files.move(
                temp,
                arquivo,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, arquivo, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
