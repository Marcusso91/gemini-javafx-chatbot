import com.google.genai.Models;
import com.google.genai.errors.ApiException;
import com.google.genai.types.Blob;
import com.google.genai.types.Candidate;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImageGeneratorServiceTest {
    private static final String MODEL = "gemini-3.1-flash-lite-image";
    private static final String PROMPT = "Havas táj";
    @Mock Models models;

    @Test
    void requestsImageModalityAndReturnsFirstPopulatedInlinePayload() {
        byte[] image = {(byte) 0x89, 0x50, 0x4E, 0x47};
        when(models.generateContent(eq(MODEL), eq(PROMPT), any(GenerateContentConfig.class)))
                .thenReturn(response(Part.fromText("text"), inlineWithoutData(),
                        inlineData("application/octet-stream", new byte[]{1}),
                        inlineImage(new byte[0]), inlineImage(image), inlineImage(new byte[]{1, 2})));

        assertArrayEquals(image, new ImageGeneratorService(models).generateImage(PROMPT));

        var config = ArgumentCaptor.forClass(GenerateContentConfig.class);
        verify(models).generateContent(eq(MODEL), eq(PROMPT), config.capture());
        assertEquals(List.of("IMAGE"), config.getValue().responseModalities().orElseThrow());
    }

    @Test
    void rejectsTextAndInlineMetadataWithoutBytes() {
        when(models.generateContent(eq(MODEL), eq(PROMPT), any(GenerateContentConfig.class)))
                .thenReturn(response(Part.fromText("no image"), inlineWithoutData()));

        var error = assertThrows(IllegalStateException.class,
                () -> new ImageGeneratorService(models).generateImage(PROMPT));
        assertEquals("A Gemini nem küldött képet.", error.getMessage());
    }

    @Test
    void rejectsEmptyPartsList() {
        when(models.generateContent(eq(MODEL), eq(PROMPT), any(GenerateContentConfig.class)))
                .thenReturn(response());

        assertThrows(IllegalStateException.class, () -> new ImageGeneratorService(models).generateImage(PROMPT));
    }

    @Test
    void missingCandidatesUsesTheNoImageMessage() {
        var empty = GenerateContentResponse.builder().build();
        when(models.generateContent(eq(MODEL), eq(PROMPT), any(GenerateContentConfig.class))).thenReturn(empty);

        var error = assertThrows(IllegalStateException.class, () -> new ImageGeneratorService(models).generateImage(PROMPT));
        assertEquals("A Gemini nem küldött képet.", error.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsInvalidPromptWithoutCallingSdk(String prompt) {
        assertThrows(IllegalArgumentException.class, () -> new ImageGeneratorService(models).generateImage(prompt));
        verifyNoInteractions(models);
    }

    @ParameterizedTest
    @CsvSource(value = {"403|PERMISSION_DENIED|API-kulcs", "429|RESOURCE_EXHAUSTED|használati korlát",
            "503|UNAVAILABLE|átmenetileg"}, delimiter = '|')
    void mapsHttpFailuresWithoutExposingRawResponse(int code, String status, String description) {
        var failure = new ApiException(code, status, "private-response-marker");
        when(models.generateContent(eq(MODEL), eq(PROMPT), any(GenerateContentConfig.class))).thenThrow(failure);

        var error = assertThrows(IllegalStateException.class, () -> new ImageGeneratorService(models).generateImage(PROMPT));
        assertTrue(error.getMessage().contains(description));
        assertFalse(error.getMessage().contains("private-response-marker"));
    }

    @Test
    void mapsTransportFailureWithoutExposingRawResponse() {
        when(models.generateContent(eq(MODEL), eq(PROMPT), any(GenerateContentConfig.class)))
                .thenThrow(new IllegalStateException("private-response-marker"));

        var error = assertThrows(IllegalStateException.class, () -> new ImageGeneratorService(models).generateImage(PROMPT));
        assertTrue(error.getMessage().contains("kapcsolatot"));
        assertFalse(error.getMessage().contains("private-response-marker"));
    }

    private static Part inlineWithoutData() {
        return Part.builder().inlineData(Blob.builder().mimeType("image/png").build()).build();
    }

    private static Part inlineImage(byte[] bytes) {
        return inlineData("image/png", bytes);
    }

    private static Part inlineData(String mimeType, byte[] bytes) {
        return Part.builder().inlineData(Blob.builder().mimeType(mimeType).data(bytes).build()).build();
    }

    private static GenerateContentResponse response(Part... parts) {
        return GenerateContentResponse.builder()
                .candidates(Candidate.builder().content(Content.builder().parts(parts).build()).build())
                .build();
    }
}
