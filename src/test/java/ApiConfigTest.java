import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ApiConfigTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void chatModelDefaultsWhenConfigurationIsAbsentOrBlank(String value) {
        assertEquals("gemini-3.8-flash", ApiConfig.chatModel(value));
    }

    @Test
    void acceptsAlternativeAndCustomModelCodes() {
        assertEquals("gemini-3.5-flash-lite", ApiConfig.chatModel(" gemini-3.5-flash-lite "));
        assertEquals("custom-model", ApiConfig.chatModel("custom-model"));
    }

    @Test
    void googleVariableTakesPrecedenceAndBlankFallsBackToGemini() {
        assertEquals("unit-test-value-a", ApiConfig.apiKey(" unit-test-value-a ", "unit-test-value-b"));
        assertEquals("unit-test-value-b", ApiConfig.apiKey("  ", " unit-test-value-b "));
        assertEquals("unit-test-value-b", ApiConfig.apiKey(null, "unit-test-value-b"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void missingCredentialNamesEnvironmentVariablesWithoutDisplayingValues(String value) {
        var error = assertThrows(IllegalStateException.class, () -> ApiConfig.apiKey(value, value));
        assertTrue(error.getMessage().contains("GOOGLE_API_KEY"));
        assertTrue(error.getMessage().contains("GEMINI_API_KEY"));
    }
}
