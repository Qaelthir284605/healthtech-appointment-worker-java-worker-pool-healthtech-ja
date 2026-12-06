import java.net.URI;

/** Runtime configuration for the worker. */
public record AppConfig(String apiKey, URI baseUri, String sourceQueue, String deadLetterQueue,
                        int maxMessages, int visibilityTimeoutSeconds) {
    public static AppConfig fromEnvironment() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("INFRAI_API_KEY is required");
        }
        return new AppConfig(key, URI.create("https://api.infrai.cc"),
                "appointment-jobs", "appointment-jobs-dlq", 5, 30);
    }
}
