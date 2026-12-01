package br.com.flordemandacaru.infrastructure.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;

/** Gerencia arquivos físicos; metadados continuam sob responsabilidade do repositório. */
public final class StorageService {

    private static final Set<String> EXTENSOES = Set.of(
        "webp",
        "png",
        "jpg",
        "jpeg"
    );
    private final Path raiz;

    public StorageService() {
        String configured = System.getenv("IMAGE_STORAGE_ROOT");
        Path cwd = Path.of("").toAbsolutePath().normalize();
        Path defaultRoot =
            cwd.getFileName() != null &&
            cwd.getFileName().toString().equalsIgnoreCase("backend")
                ? cwd.getParent()
                : cwd;
        this.raiz = Path.of(
            configured == null || configured.isBlank()
                ? defaultRoot.toString()
                : configured
        )
            .toAbsolutePath()
            .normalize();
    }

    public StorageService(Path raiz) {
        this.raiz = raiz.toAbsolutePath().normalize();
    }

    public Path gravar(
        String pastaRelativa,
        String nomeGerado,
        byte[] bytes,
        String mime
    ) throws IOException {
        if (
            bytes == null || bytes.length == 0 || bytes.length > maxBytes()
        ) throw new IllegalArgumentException(
            "Imagem vazia ou acima do limite permitido."
        );
        String ext = extensao(nomeGerado);
        if (!EXTENSOES.contains(ext)) throw new IllegalArgumentException(
            "Formato permitido: WEBP, PNG, JPG ou JPEG."
        );
        String real = detectar(bytes);
        if (
            !ext.equals(real) &&
            !(
                Set.of("jpg", "jpeg").contains(ext) &&
                Set.of("jpg", "jpeg").contains(real)
            )
        ) throw new IllegalArgumentException(
            "O conteúdo da imagem não corresponde à extensão do arquivo."
        );
        if (
            mime != null &&
            !mime.isBlank() &&
            !mime.equalsIgnoreCase("application/octet-stream") &&
            !mime.toLowerCase(Locale.ROOT).startsWith("image/")
        ) throw new IllegalArgumentException("Tipo MIME inválido para imagem.");
        Path destino = resolver(pastaRelativa).resolve(nomeGerado).normalize();
        if (!destino.startsWith(raiz)) throw new IllegalArgumentException(
            "Caminho de armazenamento inválido."
        );
        Files.createDirectories(destino.getParent());
        if (
            Files.exists(destino)
        ) throw new java.nio.file.FileAlreadyExistsException(
            destino.toString()
        );
        Path temporario = destino.resolveSibling(
            "." + nomeGerado + "." + java.util.UUID.randomUUID() + ".tmp"
        );
        try {
            Files.write(temporario, bytes, StandardOpenOption.CREATE_NEW);
            try {
                return Files.move(
                    temporario,
                    destino,
                    StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException e) {
                return Files.move(temporario, destino);
            }
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    public Path resolver(String relativo) {
        if (
            relativo == null ||
            relativo.isBlank() ||
            relativo.contains("\\") ||
            Path.of(relativo).isAbsolute()
        ) throw new IllegalArgumentException("Caminho relativo inválido.");
        Path p = raiz.resolve(relativo).normalize();
        if (
            !p.startsWith(raiz) || relativo.contains("..")
        ) throw new IllegalArgumentException(
            "Caminho fora da raiz de imagens."
        );
        Path current = raiz;
        for (Path segment : raiz.relativize(p)) {
            current = current.resolve(segment);
            if (
                Files.isSymbolicLink(current)
            ) throw new IllegalArgumentException(
                "Caminho de imagem contém um link simbólico não permitido."
            );
        }
        return p;
    }

    public void excluir(String pasta, String nome) throws IOException {
        Files.deleteIfExists(resolver(pasta).resolve(nome).normalize());
    }

    public static long maxBytes() {
        return Long.parseLong(
            System.getenv().getOrDefault("IMAGE_MAX_BYTES", "5242880")
        );
    }

    private static String extensao(String n) {
        if (
            n == null ||
            !n.matches(
                "[A-Z]{3}-[0-9]{4,}-[A-Z]{3}(?:-[0-9]{2,})?\\.(?i:webp|png|jpe?g)"
            )
        ) throw new IllegalArgumentException("Nome de imagem gerado inválido.");
        return n.substring(n.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private static String detectar(byte[] b) {
        if (
            b.length >= 16 &&
            b[0] == 'R' &&
            b[1] == 'I' &&
            b[2] == 'F' &&
            b[3] == 'F' &&
            b[8] == 'W' &&
            b[9] == 'E' &&
            b[10] == 'B' &&
            b[11] == 'P'
        ) {
            String chunk = new String(
                b,
                12,
                4,
                java.nio.charset.StandardCharsets.US_ASCII
            );
            long declared = Integer.toUnsignedLong(
                java.nio.ByteBuffer.wrap(b, 4, 4)
                    .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                    .getInt()
            );
            if (
                !Set.of("VP8 ", "VP8L", "VP8X").contains(chunk) ||
                declared + 8 != b.length
            ) throw new IllegalArgumentException(
                "Conteúdo WEBP truncado ou inválido."
            );
            return "webp";
        }
        if (
            b.length >= 8 &&
            (b[0] & 255) == 137 &&
            b[1] == 'P' &&
            b[2] == 'N' &&
            b[3] == 'G'
        ) {
            validarRaster(b);
            return "png";
        }
        if (
            b.length >= 3 &&
            (b[0] & 255) == 255 &&
            (b[1] & 255) == 216 &&
            (b[2] & 255) == 255
        ) {
            validarRaster(b);
            return "jpg";
        }
        throw new IllegalArgumentException(
            "O arquivo não contém uma imagem PNG, JPEG ou WEBP válida."
        );
    }

    private static void validarRaster(byte[] bytes) {
        try (
            var stream = ImageIO.createImageInputStream(
                new ByteArrayInputStream(bytes)
            )
        ) {
            if (stream == null) throw new IllegalArgumentException(
                "Imagem inválida."
            );
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalArgumentException(
                "Conteúdo não é uma imagem decodificável."
            );
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0),
                    h = reader.getHeight(0);
                if (
                    w <= 0 ||
                    h <= 0 ||
                    w > 10000 ||
                    h > 10000 ||
                    (long) w * h > 30_000_000L
                ) throw new IllegalArgumentException(
                    "Dimensões de imagem inválidas ou acima do limite (10000 px / 30 MP)."
                );
                if (reader.read(0) == null) throw new IllegalArgumentException(
                    "Imagem corrompida."
                );
            } finally {
                reader.dispose();
            }
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException(
                "Imagem corrompida ou ilegível.",
                e
            );
        }
    }
}
