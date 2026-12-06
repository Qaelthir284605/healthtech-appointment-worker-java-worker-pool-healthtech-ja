import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small queue client. Envelope errors are decoded before HTTP status handling. */
public final class InfraiQueueClient {
    private final HttpClient http;
    private final AppConfig config;

    public InfraiQueueClient(AppConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public void createQueues() throws IOException, InterruptedException {
        call("/v1/queue/create", "POST", "{\"name\":\"" + config.deadLetterQueue() + "\"}");
        call("/v1/queue/create", "POST", "{\"name\":\"" + config.sourceQueue()
                + "\",\"dead_letter_queue\":\"" + config.deadLetterQueue()
                + "\",\"max_retries\":3}");
    }

    public void publish(String payload) throws IOException, InterruptedException {
        String safe = payload.replace("\\", "\\\\").replace("\"", "\\\"");
        call("/v1/queue/publish", "POST", "{\"queue\":\"" + config.sourceQueue()
                + "\",\"payload\":\"" + safe + "\"}");
    }

    public String consume() throws IOException, InterruptedException {
        // queue.consume is the bounded pull used by the worker.
        return call("/v1/queue/consume", "POST", "{\"queue\":\"" + config.sourceQueue()
                + "\",\"max_messages\":" + config.maxMessages()
                + ",\"visibility_timeout\":" + config.visibilityTimeoutSeconds() + "}");
    }

    public void ack(String messageId) throws IOException, InterruptedException {
        call("/v1/queue/ack", "POST", "{\"queue\":\"" + config.sourceQueue()
                + "\",\"message_id\":\"" + messageId + "\"}");
    }

    public void nack(String messageId) throws IOException, InterruptedException {
        call("/v1/queue/nack", "POST", "{\"queue\":\"" + config.sourceQueue()
                + "\",\"message_id\":\"" + messageId + "\"}");
    }

    private String call(String path, String method, String json) throws IOException, InterruptedException {
        long delay = 250;
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(config.baseUri() + path))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + config.apiKey())
                    .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            if (body.contains("\"ok\":false")) {
                throw new IllegalStateException("Infrai request rejected: " + extract(body, "code"));
            }
            if (response.statusCode() == 429 && attempt < 3) {
                Thread.sleep(retryAfter(response));
                delay = Math.min(delay * 2, 4000);
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai service response " + response.statusCode());
            return body;
        }
        throw new IOException("queue request retry budget exhausted");
    }

    private long retryAfter(HttpResponse<String> response) {
        try { return Long.parseLong(response.headers().firstValue("Retry-After").orElse("1")) * 1000; }
        catch (NumberFormatException ignored) { return 1000; }
    }

    static String extract(String json, String field) {
        Matcher matcher = Pattern.compile("\\\"" + field + "\\\"\\s*:\\s*\\\"([^\\\"]*)").matcher(json);
        return matcher.find() ? matcher.group(1) : "unknown";
    }
}
