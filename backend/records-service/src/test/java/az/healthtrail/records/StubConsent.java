package az.healthtrail.records;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * Stand-in for consent-service's {@code /internal/access-checks}. Tests grant consents with {@link #grant};
 * every check records-service makes is kept in {@link #CHECKS}. Register with
 * {@code @DynamicPropertySource static void consent(DynamicPropertyRegistry r) { StubConsent.register(r); }}.
 */
public final class StubConsent {

    /** Request bodies records-service sent. */
    public static final List<String> CHECKS = new CopyOnWriteArrayList<>();

    /** Set true to answer 500, as if consent-service were broken. */
    public static volatile boolean down;

    private static final Map<String, String> GRANTED = new ConcurrentHashMap<>();
    private static final Pattern PATIENT = Pattern.compile("\"patientId\":\"([^\"]+)\"");
    private static final Pattern DOCTOR = Pattern.compile("\"doctorId\":\"([^\"]+)\"");
    private static final HttpServer SERVER = start();

    private StubConsent() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        registry.add("healthtrail.records.consent-url", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
    }

    /** {@code scope}: ALL or LAB_RESULTS. */
    public static void grant(String patientId, String doctorId, String scope) {
        GRANTED.put(patientId + "|" + doctorId, scope);
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/internal/access-checks", StubConsent::check);
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        CHECKS.add(body);
        String scope = GRANTED.get(find(PATIENT, body) + "|" + find(DOCTOR, body));
        String answer = scope == null ? "{\"allowed\":false}"
                : "{\"allowed\":true,\"scope\":\"%s\",\"consentId\":\"cns-test\"}".formatted(scope);
        byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(down ? 500 : 200, bytes.length);
        try (var out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String find(Pattern pattern, String body) {
        Matcher m = pattern.matcher(body);
        return m.find() ? m.group(1) : "";
    }
}
