package br.com.flordemandacaru.infrastructure.api;

import br.com.flordemandacaru.infrastructure.data.JsonFileRepository;
import br.com.flordemandacaru.infrastructure.service.CatalogService;
import br.com.flordemandacaru.infrastructure.service.OrderService;
import br.com.flordemandacaru.infrastructure.storage.StorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Executors;

/** API HTTP do e-commerce; toda persistência é local em JSON e arquivos. */
public final class ApiServer {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final JsonFileRepository DATA = new JsonFileRepository();
    private static final StorageService STORAGE = new StorageService();
    private static final CatalogService CATALOG = new CatalogService(
        DATA,
        STORAGE
    );
    private static final OrderService ORDERS = new OrderService(DATA);

    private ApiServer() {}

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(
            System.getenv().getOrDefault("API_PORT", "8800")
        );
        HttpServer server = HttpServer.create(
            new InetSocketAddress("0.0.0.0", port),
            0
        );
        server.createContext("/api", ApiServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println(
            "Flor de Mandacaru API ouvindo na porta " +
                port +
                "; JSON em " +
                DATA.getArquivo()
        );
    }

    private static void handle(HttpExchange x) throws IOException {
        x.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        x.getResponseHeaders().set(
            "Access-Control-Allow-Methods",
            "GET, POST, PUT, DELETE, OPTIONS"
        );
        x.getResponseHeaders().set(
            "Access-Control-Allow-Headers",
            "Content-Type"
        );
        if (x.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            x.sendResponseHeaders(204, -1);
            x.close();
            return;
        }
        String path = x.getRequestURI().getPath().substring("/api".length()),
            method = x.getRequestMethod().toUpperCase();
        try {
            if (path.equals("/images/") || path.startsWith("/images/")) {
                if (!method.equals("GET")) {
                    send(x, 405, Map.of("erro", "Método não permitido."));
                    return;
                }
                serveImage(x, path.substring("/images/".length()));
                return;
            }
            Object result;
            int status = 200;
            if (method.equals("GET") && path.equals("/health")) {
                var s = DATA.ler();
                result = Map.of(
                    "status",
                    "ok",
                    "persistence",
                    "json",
                    "file",
                    DATA.getArquivo().toString()
                );
            } else if (method.equals("GET") && path.equals("/catalog")) result =
                CATALOG.catalog(null);
            else if (method.equals("GET") && path.equals("/flowers")) result =
                CATALOG.flowers();
            else if (method.equals("GET") && path.equals("/ornaments")) result =
                CATALOG.ornaments();
            else if (
                method.equals("GET") && path.equals("/bouquet-sizes")
            ) result = CATALOG.bouquetSizes();
            else if (
                method.equals("GET") && path.equals("/admin/items")
            ) result = CATALOG.listarAdmin(
                query(x.getRequestURI().getRawQuery(), "q")
            );
            else if (method.equals("POST") && path.equals("/admin/colors")) {
                result = CATALOG.criarCor(readJson(x));
                status = 201;
            } else if (
                method.equals("GET") &&
                path.matches("/admin/items/[A-Z]+/[0-9]+")
            ) {
                String[] p = path.split("/");
                result = CATALOG.buscarAdmin(p[3], Long.parseLong(p[4]));
            } else if (method.equals("POST") && path.equals("/admin/items")) {
                result = CATALOG.salvar(readJson(x), null);
                status = 201;
            } else if (
                method.equals("PUT") && path.matches("/admin/items/[0-9]+")
            ) {
                long id = Long.parseLong(
                    path.substring(path.lastIndexOf('/') + 1)
                );
                result = CATALOG.salvar(readJson(x), id);
            } else if (
                method.equals("DELETE") &&
                path.matches("/admin/items/[A-Z]+/[0-9]+")
            ) {
                String[] p = path.split("/");
                CATALOG.excluir(p[3], Long.parseLong(p[4]));
                result = Map.of("removido", true);
            } else if (method.equals("POST") && path.equals("/orders")) {
                result = ORDERS.criar(readJson(x));
                status = 201;
            } else if (
                method.equals("GET") && path.startsWith("/orders/")
            ) result = ORDERS.consultar(
                path.substring("/orders/".length()),
                query(x.getRequestURI().getRawQuery(), "email")
            );
            else {
                send(x, 404, Map.of("erro", "Rota não encontrada."));
                return;
            }
            send(x, status, result);
        } catch (IllegalArgumentException e) {
            send(x, 400, Map.of("erro", safe(e)));
        } catch (OrderService.OrderNotFound e) {
            send(
                x,
                404,
                Map.of(
                    "erro",
                    "Pedido não encontrado para este número e e-mail."
                )
            );
        } catch (IOException e) {
            e.printStackTrace(System.err);
            send(x, 500, Map.of("erro", safe(e)));
        } catch (Exception e) {
            e.printStackTrace(System.err);
            send(x, 500, Map.of("erro", "Falha ao processar a solicitação."));
        }
    }

    private static JsonNode readJson(HttpExchange x) throws IOException {
        return JSON.readTree(x.getRequestBody());
    }

    private static String query(String raw, String key) {
        if (raw == null) return null;
        for (String part : raw.split("&")) {
            String[] kv = part.split("=", 2);
            if (
                kv.length == 2 &&
                URLDecoder.decode(kv[0], StandardCharsets.UTF_8).equals(key)
            ) return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
        }
        return null;
    }

    private static String safe(Exception e) {
        return e.getMessage() == null ? "Requisição inválida." : e.getMessage();
    }

    private static void serveImage(
        HttpExchange x,
        String relative
    ) throws IOException {
        try {
            Path file = STORAGE.resolver(relative);
            if (!Files.isRegularFile(file)) {
                x.sendResponseHeaders(404, -1);
                return;
            }
            String n = file.getFileName().toString().toLowerCase();
            x.getResponseHeaders().set(
                "Content-Type",
                n.endsWith(".png")
                    ? "image/png"
                    : n.endsWith(".webp")
                      ? "image/webp"
                      : "image/jpeg"
            );
            x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            byte[] b = Files.readAllBytes(file);
            x.sendResponseHeaders(200, b.length);
            try (var out = x.getResponseBody()) {
                out.write(b);
            }
        } catch (IllegalArgumentException e) {
            x.sendResponseHeaders(400, -1);
        }
    }

    private static void send(
        HttpExchange x,
        int status,
        Object body
    ) throws IOException {
        x.getResponseHeaders().set(
            "Content-Type",
            "application/json; charset=utf-8"
        );
        byte[] b = JSON.writeValueAsBytes(body);
        x.sendResponseHeaders(status, b.length);
        try (var out = x.getResponseBody()) {
            out.write(b);
        }
    }
}
