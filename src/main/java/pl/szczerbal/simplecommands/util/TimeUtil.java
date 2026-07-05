package pl.szczerbal.simplecommands.util;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Converts time between the human-readable format in YAML and epoch millis in the model.
 *
 * <p>File format: {@code yyyy-MM-dd HH:mm} (server local time). An empty/invalid entry
 * is treated as "no limit" (0).
 */
public final class TimeUtil {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private TimeUtil() {
    }

    /**
     * @return epoch millis for text in the {@code yyyy-MM-dd HH:mm} format, or 0 when empty/invalid.
     */
    public static long parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            LocalDateTime dt = LocalDateTime.parse(raw.trim(), FORMAT);
            return dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        } catch (Exception ex) {
            return 0;
        }
    }

    /**
     * @return text in {@code yyyy-MM-dd HH:mm} for the given epoch millis, or "" when 0.
     */
    public static String format(long epochMillis) {
        if (epochMillis <= 0) {
            return "";
        }
        return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
                .format(FORMAT);
    }
}
