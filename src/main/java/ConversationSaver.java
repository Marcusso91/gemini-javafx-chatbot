import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ConversationSaver {

    private final Path chatsDirectory;
    private Path currentChatFile;

    public ConversationSaver() {
        this(AppPaths.CHATS_DIR);
    }

    ConversationSaver(Path chatsDirectory) {
        this.chatsDirectory = chatsDirectory;

        try {
            Files.createDirectories(chatsDirectory);
        } catch (IOException e) {
            System.out.println(
                    "Nem sikerült létrehozni a chat mappát."
            );
        }

        startNewConversation();
    }

    public void startNewConversation() {

        String fileName =
                "chat_"
                        + LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern(
                                "yyyy-MM-dd_HH-mm-ss-SSS"
                        )
                )
                        + ".txt";

        currentChatFile =
                chatsDirectory.resolve(fileName);
    }

    public void saveMessage(String sender, String message) {

        String content =
                "[" + sender + "]"
                        + System.lineSeparator()
                        + message
                        + System.lineSeparator()
                        + System.lineSeparator();

        try {

            Files.writeString(
                    currentChatFile,
                    content,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );

        } catch (IOException e) {

            System.out.println(
                    "Nem sikerült elmenteni a beszélgetést."
            );
        }
    }

    public List<Path> getSavedChats() {

        try (var files = Files.list(chatsDirectory)) {
            return files
                    .filter(path ->
                            path.toString().endsWith(".txt")
                    )
                    .sorted(
                            Comparator.comparingLong(
                                    (Path path) -> path.toFile().lastModified()
                            ).reversed()
                    )
                    .toList();

        } catch (IOException e) {

            System.out.println(
                    "Nem sikerült beolvasni a beszélgetéseket."
            );

            return List.of();
        }
    }

    public void selectConversation(Path file) {
        currentChatFile = file;
    }
    public List<ChatMessage> loadConversation(Path file) {

        List<ChatMessage> messages =
                new ArrayList<>();

        try {

            List<String> lines =
                    Files.readAllLines(file);

            String sender = null;

            StringBuilder text =
                    new StringBuilder();

            for (String line : lines) {

                if (line.equals("[TE]")
                        || line.equals("[GEMINI]")) {

                    if (sender != null) {

                        messages.add(
                                new ChatMessage(
                                        sender,
                                        text.toString().trim()
                                )
                        );
                    }

                    if (line.equals("[TE]")) {
                        sender = "TE";
                    } else {
                        sender = "GEMINI";
                    }

                    text.setLength(0);

                } else {

                    if (text.length() > 0) {
                        text.append(
                                System.lineSeparator()
                        );
                    }

                    text.append(line);
                }
            }

            if (sender != null) {

                messages.add(
                        new ChatMessage(
                                sender,
                                text.toString().trim()
                        )
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Nem sikerült betölteni a beszélgetést."
            );
        }

        return messages;
    }

    public String getChatTitle(Path file) {

        List<ChatMessage> messages =
                loadConversation(file);

        for (ChatMessage message : messages) {

            if (message.isUser()) {

                String title =
                        message.text()
                                .replace(System.lineSeparator(), " ")
                                .trim();

                if (title.length() > 28) {
                    title = title.substring(0, 28) + "...";
                }

                return title;
            }
        }

        return "Beszélgetés";
    }

    public Path getCurrentChatFile() {
        return currentChatFile;
    }

    public boolean deleteConversation(Path file) {

        try {
            Path target = file.toAbsolutePath().normalize();
            Path directory = chatsDirectory.toAbsolutePath().normalize();

            // Csak a saját chats mappánkból engedünk törölni.
            if (!target.getParent().equals(directory)
                    || !target.getFileName().toString().endsWith(".txt")) {
                return false;
            }

            return Files.deleteIfExists(target);

        } catch (IOException e) {
            System.out.println(
                    "Nem sikerült törölni a beszélgetést: "
                            + e.getMessage()
            );
            return false;
        }
    }
}