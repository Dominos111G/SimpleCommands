package pl.szczerbal.simplecommands.util;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Konwersja czasu między czytelnym formatem w YAML a epoch millis w modelu.
 *
 * <p>Format w pliku: {@code yyyy-MM-dd HH:mm} (czas lokalny serwera). Pusty/zły
 * wpis traktowany jest jako brak ograniczenia (0).
 */
public final class TimeUtil {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private TimeUtil() {
    }

    /**
     * @return epoch millis dla tekstu w formacie {@code yyyy-MM-dd HH:mm}, lub 0 gdy puste/niepoprawne.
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
     * @return tekst {@code yyyy-MM-dd HH:mm} dla epoch millis, lub "" gdy 0.
     */
    public static String format(long epochMillis) {
        if (epochMillis <= 0) {
            return "";
        }
        return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
                .format(FORMAT);
    }
}
