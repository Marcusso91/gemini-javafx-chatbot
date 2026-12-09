import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AppPathsTest {
    @TempDir Path temp;

    @Test
    void appDataTakesPrecedenceAndCreatesChatsDirectory() throws Exception {
        Path appData = temp.resolve("Roaming Á");
        Path home = temp.resolve("home");
        checkPathsInFreshJvm(appData.toString(), home, appData, false);
        assertFalse(Files.exists(home));
    }

    @Test
    void absentAppDataFallsBackToHomeAndPublicFileServicesUseSamePaths() throws Exception {
        Path home = temp.resolve("home");
        checkPathsInFreshJvm(null, home, home, false);
        assertTrue(Files.exists(home.resolve("GeminiChat/usage.txt")));
    }

    @Test
    void blankAppDataFallsBackToHome() throws Exception {
        Path home = temp.resolve("home");
        checkPathsInFreshJvm("  ", home, home, false);
    }

    @Test
    void directoryCreationFailureDoesNotPreventPathsFromResolving() throws Exception {
        Path home = Files.createDirectory(temp.resolve("home"));
        Path blockingFile = Files.writeString(home.resolve("GeminiChat"), "keep");
        checkPathsInFreshJvm(null, home, home, true);
        assertEquals("keep", Files.readString(blockingFile));
    }

    private void checkPathsInFreshJvm(String appData, Path home, Path expectedBase, boolean blocked)
            throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> command = new ArrayList<>();
        command.add(java);
        // AppPaths initializes once per JVM. Inherit JaCoCo so each probe contributes coverage.
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(arg -> arg.startsWith("-javaagent:") && arg.contains("jacoco"))
                .forEach(command::add);
        command.addAll(List.of("-Duser.home=" + home, "-Dfile.encoding=UTF-8", "-cp",
                System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
                Probe.class.getName(), expectedBase.toString(), Boolean.toString(blocked)));

        Path output = temp.resolve("process.log");
        ProcessBuilder builder = new ProcessBuilder(command)
                .redirectErrorStream(true).redirectOutput(output.toFile());
        if (appData == null) {
            builder.environment().remove("APPDATA");
        } else {
            builder.environment().put("APPDATA", appData);
        }

        builder.environment().remove("GEMINI_LOCAL_DAILY_TARGET");
        Process process = builder.start();
        try {
            assertTrue(process.waitFor(15, TimeUnit.SECONDS), "AppPaths probe timed out");
            String log = Files.readString(output);
            assertEquals(0, process.exitValue(), log);
            if (blocked) {
                assertTrue(log.contains("Nem sikerült létrehozni"), log);
            }
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    public static class Probe {
        public static void main(String[] args) {
            Path expectedDirectory = Path.of(args[0], "GeminiChat");
            assertEquals(expectedDirectory, AppPaths.APP_DIR);
            assertEquals(expectedDirectory.resolve("chats"), AppPaths.CHATS_DIR);
            assertEquals(expectedDirectory.resolve("usage.txt"), AppPaths.USAGE_FILE);
            assertEquals(expectedDirectory.resolve("settings.txt"), AppPaths.SETTINGS_FILE);
            boolean blocked = Boolean.parseBoolean(args[1]);
            assertEquals(!blocked, Files.isDirectory(AppPaths.CHATS_DIR));
            if (!blocked) {
                assertEquals(AppPaths.CHATS_DIR, new ConversationSaver().getCurrentChatFile().getParent());
                assertEquals(500, new UsageCounter().getRemaining());
            }
        }
    }
}
