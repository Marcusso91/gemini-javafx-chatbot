import com.google.genai.Client;

public final class ApiConfig {
    static final String DEFAULT_CHAT_MODEL = "gemini-3.8-flash";

    private ApiConfig() {
    }

    static String chatModel(String configuredModel) {
        return configuredModel == null || configuredModel.isBlank()
                ? DEFAULT_CHAT_MODEL : configuredModel.strip();
    }

    static Client createClient() {
        String key = apiKey(System.getenv("GOOGLE_API_KEY"), System.getenv("GEMINI_API_KEY"));
        try {
            return Client.builder().enterprise(false).apiKey(key).build();
        } catch (RuntimeException failure) {
            throw new IllegalStateException("A Gemini kliens indítása sikertelen. Ellenőrizd a környezeti beállításokat.");
        }
    }

    static String apiKey(String googleKey, String geminiKey) {
        if (googleKey != null && !googleKey.isBlank()) {
            return googleKey.strip();
        }
        if (geminiKey != null && !geminiKey.isBlank()) {
            return geminiKey.strip();
        }
        throw new IllegalStateException("Állítsd be a GOOGLE_API_KEY vagy a GEMINI_API_KEY környezeti változót.");
    }
}
