import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ConversationSaverTest {
    @TempDir Path temp;
    private Path chats;
    private ConversationSaver saver;

    @BeforeEach
    void setUp() {
        chats = temp.resolve("chats");
        saver = new ConversationSaver(chats);
    }

    @Test
    void createsDirectoryButOnlyCreatesChatOnFirstMessageAndAppendsUnicode() {
        Path file = saver.getCurrentChatFile();
        assertEquals(chats, file.getParent());
        assertTrue(file.getFileName().toString().matches("chat_\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}-\\d{3}\\.txt"));
        assertTrue(Files.isDirectory(chats));
        assertFalse(Files.exists(file));

        String multiline = String.join(System.lineSeparator(), "Első sor", "", "Második sor");
        saver.saveMessage("TE", "Árvíztűrő tükörfúrógép");
        saver.saveMessage("GEMINI", multiline);

        assertEquals(List.of(
                new ChatMessage("TE", "Árvíztűrő tükörfúrógép"),
                new ChatMessage("GEMINI", multiline)), saver.loadConversation(file));
    }

    @Test
    void selectingAnExistingChatAppendsToItAndNewChatUsesAnotherFile() throws Exception {
        Path saved = Files.writeString(chats.resolve("legacy.txt"), "[TE]\r\nRégi\r\n");
        saver.selectConversation(saved);
        assertEquals(saved, saver.getCurrentChatFile());
        saver.saveMessage("GEMINI", "Folytatás");
        saver.startNewConversation();

        assertNotEquals(saved, saver.getCurrentChatFile());
        assertFalse(Files.exists(saver.getCurrentChatFile()));
        assertEquals(List.of(new ChatMessage("TE", "Régi"), new ChatMessage("GEMINI", "Folytatás")),
                saver.loadConversation(saved));
    }

    @Test
    void preservesLiteralRoleMarkersAndWhitespaceAfterReopening() {
        var file = saver.getCurrentChatFile();
        String markdown = "  line\r\n[TE]\r\n\r\n[GEMINI]\r\n  ";
        saver.saveMessage("TE", "árvíz");
        saver.saveMessage("GEMINI", markdown);

        var reopened = new ConversationSaver(chats);
        reopened.selectConversation(file);
        assertEquals(List.of(new ChatMessage("TE", "árvíz"), new ChatMessage("GEMINI", markdown)),
                reopened.loadConversation(file));
    }

    @Test
    void appendingDoesNotReplaceMalformedVersionedHistory() throws Exception {
        String damaged = "GeminiChat history v2\n[";
        Path file = Files.writeString(chats.resolve("damaged.txt"), damaged);
        saver.selectConversation(file);
        saver.saveMessage("TE", "új üzenet");

        assertEquals(damaged, Files.readString(file));
    }

    @Test
    void listsTxtChatsNewestFirstAndFiltersOtherExtensions() throws Exception {
        Path first = Files.writeString(chats.resolve("older.txt"), "");
        Path second = Files.writeString(chats.resolve("newer.txt"), "");
        Files.writeString(chats.resolve("ignore.json"), "");
        Files.setLastModifiedTime(first, FileTime.fromMillis(1_700_000_000_000L));
        Files.setLastModifiedTime(second, FileTime.fromMillis(1_700_000_005_000L));

        assertEquals(List.of(second, first), saver.getSavedChats());
    }

    @Test
    void supportsEmptyMessagesAndIgnoresPreambleBeforeFirstSender() throws Exception {
        Path saved = Files.writeString(chats.resolve("legacy.txt"), "preamble\n[TE]\n[GEMINI]\nVálasz");
        assertEquals(List.of(new ChatMessage("TE", ""), new ChatMessage("GEMINI", "Válasz")),
                saver.loadConversation(saved));
    }

    @Test
    void titleUsesFirstUserMessageAndTruncatesOnlyAboveTwentyEightCharacters() throws Exception {
        Path file = chats.resolve("title.txt");
        Files.writeString(file, "[GEMINI]\nÜdv\n[TE]\n" + "a".repeat(28) + "\n[TE]\nMásik");
        assertEquals("a".repeat(28), saver.getChatTitle(file));

        Files.writeString(file, "[TE]\n" + "á".repeat(29));
        assertEquals("á".repeat(28) + "...", saver.getChatTitle(file));
    }

    @Test
    void flattensWindowsLineBreaksBeforeApplyingTitleLengthLimit() throws Exception {
        Path file = chats.resolve("multiline-title.txt");
        Files.writeString(file, "[TE]\r\n" + "á".repeat(26) + "\r\nő");

        assertEquals("á".repeat(26) + " ő", saver.getChatTitle(file));
    }

    @Test
    void emptyMissingAssistantOnlyAndMalformedUtf8FilesUseFallbackTitle() throws Exception {
        Path missing = chats.resolve("missing.txt");
        Path empty = Files.createFile(chats.resolve("empty.txt"));
        Path assistantOnly = Files.writeString(chats.resolve("bot.txt"), "[GEMINI]\nSzia");
        Path invalid = Files.write(chats.resolve("bad.txt"), new byte[]{(byte) 0xC3, 0x28});

        for (Path file : List.of(missing, empty, assistantOnly, invalid)) {
            assertEquals("Beszélgetés", saver.getChatTitle(file));
        }
        assertTrue(saver.loadConversation(missing).isEmpty());
        assertTrue(saver.loadConversation(invalid).isEmpty());
    }

    @Test
    void deletionAllowsOnlyExistingTxtFilesDirectlyUnderChats() throws Exception {
        Path inside = Files.createFile(chats.resolve("inside.txt"));
        Path outside = Files.createFile(temp.resolve("outside.txt"));
        Path other = Files.createFile(chats.resolve("keep.json"));

        assertFalse(saver.deleteConversation(chats.resolve("../outside.txt")));
        assertFalse(saver.deleteConversation(other));
        assertTrue(Files.exists(outside));
        assertTrue(Files.exists(other));
        assertTrue(saver.deleteConversation(chats.resolve("./inside.txt")));
        assertFalse(saver.deleteConversation(inside));
    }

    @Test
    void handlesIoFailuresWhileListingSavingAndDeleting() throws Exception {
        Path blocked = Files.writeString(temp.resolve("blocked"), "keep", StandardCharsets.UTF_8);
        var blockedSaver = new ConversationSaver(blocked);
        Path nonEmpty = Files.createDirectory(chats.resolve("folder.txt"));
        Files.createFile(nonEmpty.resolve("child"));

        assertDoesNotThrow(() -> blockedSaver.saveMessage("TE", "message"));
        assertEquals("keep", Files.readString(blocked));
        assertTrue(blockedSaver.getSavedChats().isEmpty());
        assertFalse(saver.deleteConversation(nonEmpty));
        assertTrue(Files.isDirectory(nonEmpty));
    }
}
