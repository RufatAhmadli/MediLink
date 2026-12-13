package az.healthtrail.lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * Stand-ins for the other services lab-service calls, on one local port: identity's patient lookup.
 * Register with {@code @DynamicPropertySource static void services(DynamicPropertyRegistry r) { StubServices.register(r); }}.
 */
public final class StubServices {

    public static final String ELSHAD = """
            {"id":"pt-elshad","name":"Elshad Mammadov","birthDate":"1968-03-14","sex":"male","identifier":"MDL-1043-7720"}""";

    private static final HttpServer SERVER = start();

    private StubServices() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        registry.add("healthtrail.security.identity-url", StubServices::baseUrl);
    }

    public static String baseUrl() {
        return "http://127.0.0.1:" + SERVER.getAddress().getPort();
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/internal/patients", StubServices::patients);
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void patients(HttpExchange exchange) throws IOException {
        String uri = exchange.getRequestURI().toString();
        boolean elshad = uri.equals("/internal/patients/pt-elshad") || uri.equals("/internal/patients?number=MDL-1043-7720");
        respond(exchange, elshad ? 200 : 404, elshad ? ELSHAD : "{}");
    }

    static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
