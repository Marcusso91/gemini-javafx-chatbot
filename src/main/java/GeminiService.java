import com.google.genai.Chat;
import com.google.genai.Chats;
import com.google.genai.ResponseStream;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;

import java.util.List;
import java.util.function.Consumer;

public class GeminiService {
    private static final String EMPTY_PROMPT = "⚠ Írj be egy üzenetet!";
    private final Chats chats;
    private final String model;
    private Chat chat;

    public GeminiService() {
        this(ApiConfig.createClient().chats, System.getenv("GEMINI_CHAT_MODEL"));
    }

    GeminiService(Chats chats, String configuredModel) {
        this.chats = chats;
        this.model = ApiConfig.chatModel(configuredModel);
        newChat();
    }

    public String sendMessage(String message) {
        if (message == null || message.isBlank()) {
            return EMPTY_PROMPT;
        }
        try {
            return chat.sendMessage(message).text();
        } catch (RuntimeException failure) {
            return "⚠ " + GeminiApiErrors.message(failure);
        }
    }

    public void loadConversationHistory(List<ChatMessage> messages) {
        // The SDK expects restored history to start with a user message.
        List<Content> history = messages.stream()
                .dropWhile(message -> !message.isUser())
                .map(message -> Content.builder()
                        .role(message.isUser() ? "user" : "model")
                        .parts(Part.fromText(message.text()))
                        .build())
                .toList();
        chat = chats.create(model, null, history);
    }

    public void newChat() {
        chat = chats.create(model);
    }

    public void sendMessageStream(String message, Consumer<String> onChunk) {
        if (message == null || message.isBlank()) {
            onChunk.accept(EMPTY_PROMPT);
            return;
        }

        List<Content> previousHistory = null;
        try {
            previousHistory = chat.getHistory(true);
            try (ResponseStream<GenerateContentResponse> stream = chat.sendMessageStream(message)) {
                for (GenerateContentResponse response : stream) {
                    String text = response.text();
                    if (text != null && !text.isEmpty()) {
                        onChunk.accept(text);
                    }
                }
            }
        } catch (RuntimeException failure) {
            // An interrupted SDK stream can leave its Chat waiting for the old stream to finish.
            if (previousHistory != null) {
                chat = chats.create(model, null, previousHistory);
            }
            onChunk.accept("\n⚠ " + GeminiApiErrors.message(failure));
        }
    }
}
