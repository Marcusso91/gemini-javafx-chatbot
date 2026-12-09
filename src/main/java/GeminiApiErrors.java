import com.google.genai.errors.ApiException;

import java.util.Locale;

final class GeminiApiErrors {
    private static final String API_KEY_ERROR =
            "A Gemini elutasította a hozzáférést. Ellenőrizd az API-kulcsot és a projekt jogosultságait.";

    private GeminiApiErrors() {
    }

    static String message(RuntimeException failure) {
        if (failure instanceof ApiException api) {
            return switch (api.code()) {
                case 400 -> invalidRequest(api);
                case 401, 403 -> API_KEY_ERROR;
                case 404 -> "A kiválasztott Gemini modell nem érhető el. Ellenőrizd a modellazonosítót.";
                case 429 -> "A Gemini API elérte a projekt egyik használati korlátját. Ellenőrizd az AI Studio aktív korlátait.";
                case 500, 502, 503, 504, 529 -> "A Gemini szolgáltatás átmenetileg nem elérhető. Próbáld újra később.";
                default -> "A Gemini API elutasította a kérést.";
            };
        }
        return "A Gemini kérés sikertelen. Ellenőrizd a kapcsolatot, vagy próbáld újra.";
    }

    private static String invalidRequest(ApiException api) {
        String detail = String.valueOf(api.message()).toLowerCase(Locale.ROOT);
        if (detail.contains("api_key_invalid") || detail.contains("api key not valid")) {
            return API_KEY_ERROR;
        }
        return "A Gemini API érvénytelen kérést kapott. Ellenőrizd a bemenetet és a projektbeállításokat.";
    }
}
