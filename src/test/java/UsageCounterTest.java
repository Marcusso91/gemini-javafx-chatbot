import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsageCounterTest {
    private static final Instant JUST_BEFORE_MIDNIGHT = Instant.parse("2026-04-04T21:59:59Z");
    private static final ZoneId BUDAPEST = ZoneId.of("Europe/Budapest");
    @TempDir Path temp;
    private Path usageFile;
    private Clock clock;

    @BeforeEach
    void setUp() {
        usageFile = temp.resolve("usage.txt");
        clock = Clock.fixed(JUST_BEFORE_MIDNIGHT, BUDAPEST);
    }

    @Test
    void createsFullAllowanceAndPersistsConsumptionAcrossInstances() throws Exception {
        var counter = new UsageCounter(usageFile, clock, 500);
        assertEquals(500, counter.getRemaining());
        assertTrue(Files.readString(usageFile).contains("Dátum: 2026-04-04"));
        assertEquals(499, counter.useOne());
        assertEquals(499, new UsageCounter(usageFile, clock, 500).getRemaining());
        assertTrue(Files.readString(usageFile).contains("499 / 500"));
    }

    @ParameterizedTest
    @CsvSource({"-6,0", "0,0", "1,1", "499,499", "500,500", "501,500"})
    void clampsStoredAllowanceAndDoesNotUnderflow(int stored, int expected) throws Exception {
        writeAllowance("2026-04-04", "" + stored);
        var counter = new UsageCounter(usageFile, clock, 500);

        assertEquals(expected, counter.getRemaining());
        assertEquals(Math.max(0, expected - 1), counter.useOne());
        assertEquals(Math.max(0, expected - 1), new UsageCounter(usageFile, clock, 500).getRemaining());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-04-03", "2026-04-05"})
    void resetsAllowanceWhenStoredDateDiffers(String savedDate) throws Exception {
        writeAllowance(savedDate, "10");
        assertEquals(500, new UsageCounter(usageFile, clock, 500).getRemaining());
        assertTrue(Files.readString(usageFile).contains("Dátum: 2026-04-04"));
    }

    @Test
    void resetsAtLocalMidnightBeforeConsumingAnotherMessage() throws Exception {
        Clock advancingClock = mock(Clock.class);
        when(advancingClock.getZone()).thenReturn(BUDAPEST);
        when(advancingClock.instant()).thenReturn(JUST_BEFORE_MIDNIGHT);
        var counter = new UsageCounter(usageFile, advancingClock, 500);
        assertEquals(499, counter.useOne());

        when(advancingClock.instant()).thenReturn(JUST_BEFORE_MIDNIGHT.plusSeconds(1));
        assertEquals(499, counter.useOne());
        assertTrue(Files.readString(usageFile).contains("Dátum: 2026-04-05"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid|12", "2026-04-04|unknown", "2026-04-04|2147483648"})
    void recoversFromCorruptDateOrCounter(String data) throws Exception {
        String[] parts = data.split("\\|");
        writeAllowance(parts[0], parts[1]);

        assertEquals(500, new UsageCounter(usageFile, clock, 500).getRemaining());
        assertTrue(Files.readString(usageFile).contains("500 / 500"));
    }

    @Test
    void truncatedFileUsesDefaultAndNextConsumptionWritesCompleteState() throws Exception {
        Files.writeString(usageFile, "Dátum: 2026-04-04");
        var counter = new UsageCounter(usageFile, clock, 500);

        assertEquals(500, counter.getRemaining());
        assertEquals(499, counter.useOne());
        assertEquals(499, new UsageCounter(usageFile, clock, 500).getRemaining());
    }

    @Test
    void keepsInMemoryStateWhenPathCannotBeReadOrWritten() throws Exception {
        Files.createDirectory(usageFile);
        var counter = new UsageCounter(usageFile, clock, 500);

        assertEquals(500, counter.getRemaining());
        assertEquals(499, counter.useOne());
        assertTrue(Files.isDirectory(usageFile));
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL,500", "'  ',500", "bad,500", "0,500", "-1,500",
            "2147483648,500", "1,1", "' 200 ',200"}, nullValues = "NULL")
    void parsesPositiveLocalTargetsAndDefaultsInvalidValues(String value, int expected) {
        assertEquals(expected, UsageCounter.parseDailyTarget(value));
    }

    @ParameterizedTest
    @CsvSource({"30,0", "50,0", "120,70", "600,550"})
    void changingTheTargetPreservesTheCountRecordedSoFar(int newTarget, int expected) throws Exception {
        writeAllowance("2026-04-04", "450");

        var counter = new UsageCounter(usageFile, clock, newTarget);

        assertEquals(newTarget, counter.getDailyTarget());
        assertEquals(expected, counter.getRemaining());
        assertTrue(Files.readString(usageFile).contains(expected + " / " + newTarget));
        assertEquals(expected, new UsageCounter(usageFile, clock, newTarget).getRemaining());
    }

    private void writeAllowance(String date, String remaining) throws Exception {
        Files.writeString(usageFile, "Dátum: " + date + "\nMai hátralévő üzenetek: " + remaining + " / 500");
    }
}
