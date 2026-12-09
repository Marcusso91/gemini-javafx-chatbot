import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ChatMessageTest {
    @Test
    void preservesUnicodeAndWhitespaceAndUsesRecordValueEquality() {
        var message = new ChatMessage("TE", " Árvíztűrő\n");
        assertAll(
                () -> assertEquals("TE", message.sender()),
                () -> assertEquals(" Árvíztűrő\n", message.text()),
                () -> assertTrue(message.isUser()),
                () -> assertEquals(new ChatMessage("TE", message.text()), message),
                () -> assertEquals(new ChatMessage("TE", message.text()).hashCode(), message.hashCode()),
                () -> assertNotEquals(new ChatMessage("GEMINI", message.text()), message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GEMINI", "te", "TE ", ""})
    void onlyExactSenderTagIsAUser(String sender) {
        assertFalse(new ChatMessage(sender, "").isUser());
    }

    @Test
    void nullSenderIsRejectedWhenClassifyingTheMessage() {
        assertThrows(NullPointerException.class, () -> new ChatMessage(null, "text").isUser());
    }
}
