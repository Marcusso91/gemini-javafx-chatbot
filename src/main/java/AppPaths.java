import java.io.*;
import java.nio.file.*;

public final class AppPaths {

    public static final Path APP_DIR;
    public static final Path CHATS_DIR;
    public static final Path USAGE_FILE;
    public static final Path SETTINGS_FILE;

    static {
        String appData = System.getenv("APPDATA");

        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }

        APP_DIR = Paths.get(
                appData,
                "GeminiChat"
        );

        CHATS_DIR = APP_DIR.resolve("chats");
        USAGE_FILE = APP_DIR.resolve("usage.txt");
        SETTINGS_FILE = APP_DIR.resolve("settings.txt");

        try {
            Files.createDirectories(CHATS_DIR);
        } catch (IOException e) {
            System.out.println(
                    "Nem sikerült létrehozni az alkalmazás mappáját."
            );
        }
    }

    private AppPaths() {
    }
}
