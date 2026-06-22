package pl.szczerbal.simplecommands.util;

import net.md_5.bungee.api.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pomocnik do kolorowania tekstu.
 *
 * <p>Obsługuje klasyczne kody {@code &a}, {@code &c} itd. oraz kolory HEX w formacie
 * {@code &#RRGGBB}. Celowo używamy {@code net.md_5.bungee.api.ChatColor} (dostępne
 * w Paper/Spigot), aby utrzymać kompatybilność od 1.20 do najnowszych wersji bez
 * uzależniania kodu od konkretnego API Adventure danej wersji.
 */
public final class TextUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private TextUtil() {
    }

    public static String color(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        // Najpierw zamieniamy kody HEX, potem klasyczne kody '&'.
        Matcher matcher = HEX_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String hex = matcher.group(1);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(ChatColor.of("#" + hex).toString()));
        }
        matcher.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }
}
