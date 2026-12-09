import com.google.genai.Models;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.Part;

import java.util.List;

public class ImageGeneratorService {
    private static final String MODEL = "gemini-3.1-flash-lite-image";
    private final Models models;

    public ImageGeneratorService() {
        this(ApiConfig.createClient().models);
    }

    ImageGeneratorService(Models models) {
        this.models = models;
    }

    public byte[] generateImage(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("Először írj be egy képleírást!");
        }

        GenerateContentConfig config = GenerateContentConfig.builder()
                .responseModalities("IMAGE")
                .build();
        List<Part> parts;
        try {
            parts = models.generateContent(MODEL, prompt, config).parts();
        } catch (RuntimeException failure) {
            throw new IllegalStateException(GeminiApiErrors.message(failure));
        }

        if (parts != null) {
            for (Part part : parts) {
                var image = part.inlineData();
                if (image.isEmpty() || image.get().mimeType().filter(type -> !type.startsWith("image/")).isPresent()) {
                    continue;
                }
                byte[] data = image.get().data().orElse(null);
                if (data != null && data.length > 0) {
                    return data;
                }
            }
        }
        throw new IllegalStateException("A Gemini nem küldött képet.");
    }
}
