package az.healthtrail.lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * Stand-ins for the other services lab-service calls, on one local port: identity's patient lookup and records'
 * inbox for published results. The outbox relay waits an hour, so tests run it themselves.
 * Register with {@code @DynamicPropertySource static void services(DynamicPropertyRegistry r) { StubServices.register(r); }}.
 */
public final class StubServices {

    public static final String ELSHAD = """
            {"id":"pt-elshad","name":"Elshad Mammadov","birthDate":"1968-03-14","sex":"male","identifier":"MDL-1043-7720"}""";

    /** Bodies records-service received at {@code /internal/lab-results}. */
    public static final List<String> RECORDS_RECEIVED = new CopyOnWriteArrayList<>();

    /** What records-service answers; set 503 to act as if it were down. */
    public static volatile int recordsStatus = 200;

    private static final HttpServer SERVER = start();

    private StubServices() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        registry.add("healthtrail.security.identity-url", StubServices::baseUrl);
        registry.add("healthtrail.lab.records-url", StubServices::baseUrl);
        registry.add("healthtrail.lab.outbox.poll-interval", () -> "1h");
    }

    public static String baseUrl() {
        return "http://127.0.0.1:" + SERVER.getAddress().getPort();
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/internal/patients", StubServices::patients);
            server.createContext("/internal/lab-results", StubServices::labResults);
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

    private static void labResults(HttpExchange exchange) throws IOException {
        int status = recordsStatus;
        if (status == 200) {
            RECORDS_RECEIVED.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        }
        respond(exchange, status, "{}");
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
