package br.com.flordemandacaru.infrastructure.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StorageServiceTest {

    @TempDir
    Path temp;

    @Test
    void gravaResolveEExcluiImagemValida() throws Exception {
        StorageService storage = new StorageService(temp);
        byte[] png = pngValido();

        Path gravado = storage.gravar(
            "plantas/PLT-0001",
            "PLT-0001-EDI.png",
            png,
            "image/png"
        );

        assertTrue(Files.exists(gravado));
        assertArrayEquals(
            png,
            Files.readAllBytes(
                storage.resolver("plantas/PLT-0001/PLT-0001-EDI.png")
            )
        );
        storage.excluir("plantas/PLT-0001", "PLT-0001-EDI.png");
        assertFalse(Files.exists(gravado));
    }

    @Test
    void rejeitaBytesVaziosExtensaoInvalidaEConteudoQueNaoCombina() throws Exception {
        StorageService storage = new StorageService(temp);
        byte[] png = pngValido();

        assertThrows(IllegalArgumentException.class, () ->
            storage.gravar(
                "plantas",
                "PLT-0001-EDI.png",
                new byte[0],
                "image/png"
            )
        );
        assertThrows(IllegalArgumentException.class, () ->
            storage.gravar("plantas", "PLT-0001-EDI.gif", png, "image/gif")
        );
        assertThrows(IllegalArgumentException.class, () ->
            storage.gravar("plantas", "PLT-0001-EDI.jpg", png, "image/jpeg")
        );
    }

    @Test
    void rejeitaMimeQueNaoSejaImagem() throws Exception {
        StorageService storage = new StorageService(temp);

        assertThrows(IllegalArgumentException.class, () ->
            storage.gravar(
                "plantas",
                "PLT-0001-EDI.png",
                pngValido(),
                "text/plain"
            )
        );
    }

    @Test
    void impedeCaminhosAbsolutosETravessiaDaRaiz() {
        StorageService storage = new StorageService(temp);

        assertThrows(IllegalArgumentException.class, () ->
            storage.resolver("../fora")
        );
        assertThrows(IllegalArgumentException.class, () ->
            storage.resolver("plantas/../../fora")
        );
        assertThrows(IllegalArgumentException.class, () ->
            storage.resolver(temp.resolve("fora.png").toString())
        );
    }

    @Test
    void naoSobrescreveArquivoExistente() throws Exception {
        StorageService storage = new StorageService(temp);
        storage.gravar(
            "plantas/PLT-0001",
            "PLT-0001-EDI.png",
            pngValido(),
            "image/png"
        );

        assertThrows(java.nio.file.FileAlreadyExistsException.class, () ->
            storage.gravar(
                "plantas/PLT-0001",
                "PLT-0001-EDI.png",
                pngValido(),
                "image/png"
            )
        );
    }

    private static byte[] pngValido() throws Exception {
        BufferedImage image = new BufferedImage(
            2,
            2,
            BufferedImage.TYPE_INT_RGB
        );
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return output.toByteArray();
        }
    }
}
