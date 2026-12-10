import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ConversationSaver {

    private static final String FORMAT_HEADER = "GeminiChat history v2\n";
    private static final ObjectMapper HISTORY_MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final TypeReference<List<ChatMessage>> HISTORY_TYPE = new TypeReference<>() {};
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

    public synchronized void saveMessage(String sender, String message) {
        Path file = currentChatFile;
        Path pending = null;
        try {
            List<ChatMessage> messages = Files.notExists(file) ? new ArrayList<>() : readConversation(file);
            messages.add(new ChatMessage(sender, message));
            pending = Files.createTempFile(chatsDirectory, "chat-", ".pending");
            Files.writeString(pending, FORMAT_HEADER
                    + HISTORY_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(messages));
            Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            System.out.println("Nem sikerült elmenteni a beszélgetést.");
        } finally {
            if (pending != null) {
                try {
                    Files.deleteIfExists(pending);
                } catch (IOException failure) {
                    System.out.println("Nem sikerült eltávolítani az átmeneti mentést.");
                }
            }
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
        try {
            return readConversation(file);
        } catch (IOException failure) {
            System.out.println("Nem sikerült betölteni a beszélgetést.");
            return List.of();
        }
    }

    private List<ChatMessage> readConversation(Path file) throws IOException {
        String contents = Files.readString(file);
        if (contents.startsWith(FORMAT_HEADER)) {
            List<ChatMessage> saved = HISTORY_MAPPER.readValue(
                    contents.substring(FORMAT_HEADER.length()), HISTORY_TYPE);
            if (saved == null || saved.stream().anyMatch(message ->
                    message == null || message.sender() == null || message.text() == null)) {
                throw new IOException("Invalid conversation records");
            }
            return saved;
        }
        List<String> lines = contents.lines().toList();
        List<ChatMessage> messages = new ArrayList<>();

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
        return messages;
    }

    public String getChatTitle(Path file) {

        List<ChatMessage> messages =
                loadConversation(file);

        for (ChatMessage message : messages) {

            if (message.isUser()) {

                String title =
                        message.text()
                                .replaceAll("\\R", " ")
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