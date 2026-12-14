package az.healthtrail.consent;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * Stand-in for identity-service's public doctor directory. Register with
 * {@code @DynamicPropertySource static void identity(DynamicPropertyRegistry r) { StubIdentity.register(r); }}.
 */
public final class StubIdentity {

    private static final Map<String, String> DOCTORS = Map.of(
            "pr-hasanova", """
                    {"id":"pr-hasanova","name":"Dr. Leyla Hasanova","sex":"female","specialty":"Cardiologist",
                     "organizationId":"org-bcc","languages":["az","ru"],"bio":"","yearsExperience":14}""",
            "pr-aliyev", """
                    {"id":"pr-aliyev","name":"Dr. Rauf Aliyev","sex":"male","specialty":"Endocrinologist",
                     "organizationId":"org-aile","languages":["az"],"bio":"","yearsExperience":20}""");

    private static final HttpServer SERVER = start();

    private StubIdentity() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        registry.add("healthtrail.security.identity-url", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/directory/practitioners/", StubIdentity::practitioner);
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void practitioner(HttpExchange exchange) throws IOException {
        String id = exchange.getRequestURI().getPath().substring("/api/directory/practitioners/".length());
        String body = DOCTORS.getOrDefault(id, "{}");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(DOCTORS.containsKey(id) ? 200 : 404, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
