import java.io.*;
import java.nio.file.*;
import java.time.*;

public class UsageCounter {

    static final int DEFAULT_DAILY_TARGET = 500;

    private final Path filePath;
    private final Clock clock;
    private final int dailyTarget;

    private LocalDate date;
    private int remaining;

    public UsageCounter() {
        this(AppPaths.USAGE_FILE, Clock.systemDefaultZone(),
                parseDailyTarget(System.getenv("GEMINI_LOCAL_DAILY_TARGET")));
    }

    UsageCounter(Path filePath, Clock clock, int dailyTarget) {
        this.filePath = filePath;
        this.clock = clock;
        this.dailyTarget = dailyTarget;
        load();
    }

    static int parseDailyTarget(String value) {
        if (value != null && !value.isBlank()) {
            try {
                int target = Integer.parseInt(value.strip());
                if (target > 0) {
                    return target;
                }
            } catch (NumberFormatException ignored) {
                // Invalid configuration uses the original local target.
            }
        }
        return DEFAULT_DAILY_TARGET;
    }

    public int getDailyTarget() {
        return dailyTarget;
    }

    private void load() {

        date = LocalDate.now(clock);
        remaining = dailyTarget;

        if (!Files.exists(filePath)) {
            save();
            return;
        }

        try {

            String content = Files.readString(filePath);

            String[] lines = content.split("\\R");

            if (lines.length >= 2) {

                String dateText =
                        lines[0].replace(
                                "Dátum: ",
                                ""
                        ).trim();

                LocalDate savedDate =
                        LocalDate.parse(dateText);


                String[] savedUsage = lines[1].replace("Mai hátralévő üzenetek: ", "").split("/", 2);
                int savedRemaining = Integer.parseInt(savedUsage[0].strip());
                int savedTarget = savedUsage.length == 2 ? parseDailyTarget(savedUsage[1]) : dailyTarget;
                if (savedDate.equals(date)) {
                    int used = savedTarget - Math.max(0, Math.min(savedTarget, savedRemaining));
                    remaining = Math.max(0, dailyTarget - used);
                    if (savedTarget != dailyTarget) {
                        save();
                    }
                } else {

                    reset();
                }
            }

        } catch (Exception e) {

            System.out.println(
                    "A számláló fájl nem olvasható."
            );

            reset();
        }
    }

    public int useOne() {

        checkDate();

        if (remaining > 0) {
            remaining--;
        }

        save();

        return remaining;
    }

    public int getRemaining() {

        checkDate();

        return remaining;
    }

    private void checkDate() {

        if (!date.equals(LocalDate.now(clock))) {
            reset();
        }
    }

    private void reset() {

        date = LocalDate.now(clock);
        remaining = dailyTarget;

        save();
    }

    private void save() {

        try {

            String content =
                    "Dátum: "
                            + date
                            + System.lineSeparator()
                            + "Mai hátralévő üzenetek: "
                            + remaining
                            + " / "
                            + dailyTarget;

            Files.writeString(
                    filePath,
                    content
            );

        } catch (IOException e) {

            System.out.println(
                    "Nem sikerült elmenteni a számlálót."
            );
        }
    }
}