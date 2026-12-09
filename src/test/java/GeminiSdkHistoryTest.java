import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.genai.ApiResponse;
import com.google.genai.Client;
import com.google.genai.Models;
import com.google.genai.ResponseStream;
import com.google.genai.types.Candidate;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class GeminiSdkHistoryTest {
    private static final String MODEL = "gemini-3.8-flash";
    @Captor ArgumentCaptor<List<Content>> requests;

    @Test
    void realSdkChatCarriesRestoredAndNewTurnsAcrossStreamAndSyncWithMockedTransport() {
        ApiResponse sse = mock(ApiResponse.class);
        String payload = """
                data: {"candidates":[{"content":{"role":"model","parts":[{"text":"első "}]}}]}

                data: {"candidates":[{"content":{"role":"model","parts":[{"text":"rész"}]},"finishReason":"STOP"}]}

                """;
        when(sse.getBody()).thenReturn(ResponseBody.create(payload, MediaType.get("text/event-stream")));
        var localStream = new ResponseStream<>(GenerateContentResponse.class, sse, new SseConverter(), "convert");
        var syncAnswer = GenerateContentResponse.builder()
                .candidates(Candidate.builder().content(content("model", "szinkron válasz")).build())
                .build();

        // Intercept every Models instance before creating the real Client and real SDK Chat.
        try (var transport = mockConstruction(Models.class);
             Client client = Client.builder().enterprise(false).apiKey("local-unit-test-value").build()) {
            var service = new GeminiService(client.chats, null);
            service.loadConversationHistory(List.of(new ChatMessage("TE", "korábbi kérdés"),
                    new ChatMessage("GEMINI", "korábbi válasz")));
            Models modelTransport = transport.constructed().get(transport.constructed().size() - 1);
            when(modelTransport.generateContentStream(eq(MODEL), anyList(), isNull())).thenReturn(localStream);
            when(modelTransport.generateContent(eq(MODEL), anyList(), isNull())).thenReturn(syncAnswer);
            List<String> chunks = new ArrayList<>();

            service.sendMessageStream("új kérdés", chunks::add);
            assertEquals(List.of("első ", "rész"), chunks);
            assertEquals("szinkron válasz", service.sendMessage("következő kérdés"));

            verify(modelTransport).generateContentStream(eq(MODEL), requests.capture(), isNull());
            assertEquals(List.of(content("user", "korábbi kérdés"), content("model", "korábbi válasz"),
                    content("user", "új kérdés")), requests.getValue());

            verify(modelTransport).generateContent(eq(MODEL), requests.capture(), isNull());
            List<Content> inputs = requests.getValue();
            assertEquals(List.of(content("user", "korábbi kérdés"), content("model", "korábbi válasz"),
                    content("user", "új kérdés")), inputs.subList(0, 3));
            List<Content> streamedTurn = inputs.subList(3, inputs.size() - 1);
            assertTrue(streamedTurn.stream().allMatch(entry -> entry.role().orElseThrow().equals("model")));
            assertEquals("első rész", String.join("", streamedTurn.stream()
                    .flatMap(entry -> entry.parts().orElseThrow().stream())
                    .map(part -> part.text().orElse("")).toList()));
            assertEquals(content("user", "következő kérdés"), inputs.get(inputs.size() - 1));
            verify(sse, atLeastOnce()).close();
        }
    }

    public static final class SseConverter {
        public JsonNode convert(JsonNode response, ObjectNode unused) {
            return response;
        }
    }

    private static Content content(String role, String value) {
        return Content.builder().role(role).parts(Part.fromText(value)).build();
    }
}
