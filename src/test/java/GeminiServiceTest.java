import com.google.common.collect.ImmutableList;
import com.google.genai.Chat;
import com.google.genai.Chats;
import com.google.genai.ResponseStream;
import com.google.genai.errors.ApiException;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeminiServiceTest {
    private static final String DEFAULT_MODEL = "gemini-3.8-flash";
    private static final String ALTERNATIVE_MODEL = "gemini-3.5-flash-lite";
    private static final String SENSITIVE_DETAIL = "private-response-marker";
    @Mock Chats chats;
    @Mock Chat chat;
    @Mock ResponseStream<GenerateContentResponse> stream;
    @Captor ArgumentCaptor<List<Content>> history;
    private GeminiService service;

    @BeforeEach
    void setUp() {
        when(chats.create(DEFAULT_MODEL)).thenReturn(chat);
        service = new GeminiService(chats, null);
    }

    @Test
    void synchronousReplyReturnsTextAndForwardsThePrompt() {
        GenerateContentResponse reply = response("Üdv!");
        when(chat.sendMessage("Szia!")).thenReturn(reply);

        assertEquals("Üdv!", service.sendMessage("Szia!"));
        verify(chat).sendMessage("Szia!");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void rejectsBlankPromptsBeforeTheSdkIsCalled(String prompt) {
        List<String> chunks = new ArrayList<>();
        service.sendMessageStream(prompt, chunks::add);

        assertEquals(List.of(service.sendMessage(prompt)), chunks);
        assertTrue(chunks.get(0).contains("Írj be"));
        verifyNoInteractions(chat, stream);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "400|INVALID_ARGUMENT|bad payload|érvénytelen",
            "400|INVALID_ARGUMENT|API_KEY_INVALID|API-kulcs",
            "400|INVALID_ARGUMENT|API key not valid|API-kulcs",
            "401|UNAUTHENTICATED|denied|API-kulcs",
            "403|PERMISSION_DENIED|denied|API-kulcs",
            "404|NOT_FOUND|model missing|modell nem érhető",
            "429|RESOURCE_EXHAUSTED|quota reached|használati korlát",
            "500|INTERNAL|internal error|átmenetileg",
            "502|BAD_GATEWAY|temporary error|átmenetileg",
            "503|UNAVAILABLE|overload|átmenetileg",
            "504|DEADLINE_EXCEEDED|deadline|átmenetileg",
            "529|OVERLOADED|overload|átmenetileg",
            "418|OTHER|other|elutasította"
    }, delimiter = '|')
    void mapsTypedHttpErrorsAndHidesRawDetails(int code, String status, String detail, String expected) {
        when(chat.sendMessage("kérdés")).thenThrow(new ApiException(code, status, detail + " " + SENSITIVE_DETAIL));

        String result = service.sendMessage("kérdés");
        assertTrue(result.contains(expected), result);
        assertFalse(result.contains(SENSITIVE_DETAIL));
    }

    @Test
    void doesNotInferAnHttpStatusOrExposeDetailsFromTransportException() {
        when(chat.sendMessage("kérdés")).thenThrow(new IllegalStateException("port 429 " + SENSITIVE_DETAIL));

        String result = service.sendMessage("kérdés");
        assertTrue(result.contains("kapcsolatot"));
        assertFalse(result.contains("429"));
        assertFalse(result.contains(SENSITIVE_DETAIL));
    }

    @Test
    void streamingIgnoresEmptyChunksPreservesOrderAndClosesStream() {
        when(chat.sendMessageStream("kérdés")).thenReturn(stream);
        var replies = List.of(response(null), response("Első"), response(""), response(" második"));
        when(stream.iterator()).thenReturn(replies.iterator());
        List<String> chunks = new ArrayList<>();

        service.sendMessageStream("kérdés", chunks::add);

        assertEquals(List.of("Első", " második"), chunks);
        verify(stream).close();
    }

    @Test
    void emptyStreamEmitsNoChunksAndStillCloses() {
        when(chat.sendMessageStream("kérdés")).thenReturn(stream);
        when(stream.iterator()).thenReturn(List.<GenerateContentResponse>of().iterator());

        service.sendMessageStream("kérdés", chunk -> fail("Unexpected chunk"));
        verify(stream).close();
    }

    @ParameterizedTest
    @CsvSource(value = {"429|RESOURCE_EXHAUSTED|használati korlát", "503|UNAVAILABLE|átmenetileg",
            "404|NOT_FOUND|modell nem érhető"}, delimiter = '|')
    void streamingFailureBeforeTheFirstChunkProducesOneSafeError(int code, String status, String expected) {
        when(chat.sendMessageStream("kérdés")).thenThrow(new ApiException(code, status, SENSITIVE_DETAIL));
        List<String> chunks = new ArrayList<>();

        service.sendMessageStream("kérdés", chunks::add);

        assertEquals(1, chunks.size());
        assertTrue(chunks.get(0).contains(expected));
        assertFalse(chunks.get(0).contains(SENSITIVE_DETAIL));
        verifyNoInteractions(stream);
    }

    @Test
    @SuppressWarnings("unchecked")
    void midStreamFailureClosesTheStreamAndRecreatesChatWithPreviousTurns() {
        var previous = ImmutableList.of(content("user", "régi kérdés"), content("model", "régi válasz"));
        Chat recoveredChat = mock(Chat.class);
        Iterator<GenerateContentResponse> iterator = mock(Iterator.class);
        GenerateContentResponse partial = response("Részlet");
        GenerateContentResponse retryReply = response("Sikerült");
        when(chat.getHistory(true)).thenReturn(previous);
        when(chats.create(DEFAULT_MODEL, null, previous)).thenReturn(recoveredChat);
        when(iterator.hasNext()).thenReturn(true, true);
        when(iterator.next()).thenReturn(partial).thenThrow(new ApiException(503, "UNAVAILABLE", SENSITIVE_DETAIL));
        when(chat.sendMessageStream("kérdés")).thenReturn(stream);
        when(stream.iterator()).thenReturn(iterator);
        when(recoveredChat.sendMessage("újrapróbálás")).thenReturn(retryReply);
        List<String> chunks = new ArrayList<>();

        service.sendMessageStream("kérdés", chunks::add);

        assertEquals(2, chunks.size());
        assertEquals("Részlet", chunks.get(0));
        assertTrue(chunks.get(1).contains("átmenetileg"));
        assertFalse(chunks.get(1).contains(SENSITIVE_DETAIL));
        assertEquals("Sikerült", service.sendMessage("újrapróbálás"));
        verify(stream).close();
        verify(chats).create(DEFAULT_MODEL, null, previous);
    }

    @Test
    void failedRecoveryRetainsPreviousHistoryForTheNextRequest() {
        var previous = ImmutableList.of(content("user", "régi kérdés"), content("model", "régi válasz"));
        Chat recoveredChat = mock(Chat.class);
        GenerateContentResponse retryReply = response("Sikerült");
        when(chat.getHistory(true)).thenReturn(previous);
        when(chat.sendMessageStream("kérdés")).thenThrow(new ApiException(503, "UNAVAILABLE", SENSITIVE_DETAIL));
        when(chats.create(DEFAULT_MODEL, null, previous))
                .thenThrow(new IllegalStateException(SENSITIVE_DETAIL))
                .thenReturn(recoveredChat);
        when(recoveredChat.sendMessage("újrapróbálás")).thenReturn(retryReply);
        List<String> chunks = new ArrayList<>();

        assertFalse(service.sendMessageStream("kérdés", chunks::add));
        assertEquals(1, chunks.size());
        assertFalse(chunks.get(0).contains(SENSITIVE_DETAIL));
        assertEquals("Sikerült", service.sendMessage("újrapróbálás"));
        verify(chats, times(2)).create(DEFAULT_MODEL, null, previous);
    }

    @Test
    void reconstructedChatUsesCorrectRolesAndReceivesBothSyncAndStreamingCalls() {
        Chat existingChat = mock(Chat.class);
        when(chats.create(eq(DEFAULT_MODEL), isNull(), anyList())).thenReturn(existingChat);
        GenerateContentResponse reply = response("új válasz");
        when(existingChat.sendMessage("synchronous")).thenReturn(reply);
        when(existingChat.sendMessageStream("streamed")).thenReturn(stream);
        when(stream.iterator()).thenReturn(List.of(reply).iterator());
        service.loadConversationHistory(List.of(new ChatMessage("TE", "régi kérdés"),
                new ChatMessage("GEMINI", "régi válasz")));
        List<String> chunks = new ArrayList<>();

        assertEquals("új válasz", service.sendMessage("synchronous"));
        service.sendMessageStream("streamed", chunks::add);

        verify(chats).create(eq(DEFAULT_MODEL), isNull(), history.capture());
        assertEquals(List.of(content("user", "régi kérdés"), content("model", "régi válasz")),
                history.getValue());
        assertEquals(List.of("új válasz"), chunks);
        verifyNoInteractions(chat);
    }

    @Test
    void reloadReplacesOldHistoryAndNewChatUsesTheSameConfiguredModel() {
        when(chats.create(ALTERNATIVE_MODEL)).thenReturn(chat);
        GeminiService alternative = new GeminiService(chats, "  " + ALTERNATIVE_MODEL + " ");
        alternative.loadConversationHistory(List.of(new ChatMessage("TE", "régebbi")));
        alternative.loadConversationHistory(List.of(new ChatMessage("GEMINI", "árva válasz"),
                new ChatMessage("TE", "aktuális")));
        alternative.newChat();

        verify(chats, times(2)).create(ALTERNATIVE_MODEL);
        verify(chats, times(2)).create(eq(ALTERNATIVE_MODEL), isNull(), history.capture());
        assertEquals(List.of(List.of(content("user", "régebbi")), List.of(content("user", "aktuális"))),
                history.getAllValues());
    }

    @Test
    void restoresAnEmptyHistoryWithoutInventingTurns() {
        service.loadConversationHistory(List.of());
        verify(chats).create(DEFAULT_MODEL, null, List.of());
    }

    private static Content content(String role, String value) {
        return Content.builder().role(role).parts(Part.fromText(value)).build();
    }

    private static GenerateContentResponse response(String text) {
        GenerateContentResponse response = mock(GenerateContentResponse.class);
        when(response.text()).thenReturn(text);
        return response;
    }
}
