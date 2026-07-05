package pl.szczerbal.simplecommands.util;

import net.md_5.bungee.api.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helper for coloring text.
 *
 * <p>Supports classic codes like {@code &a}, {@code &c}, etc. as well as HEX colors in
 * the {@code &#RRGGBB} format. We deliberately use {@code net.md_5.bungee.api.ChatColor}
 * (available in Paper/Spigot) to keep compatibility from 1.20 to the latest versions
 * without tying the code to a specific version's Adventure API.
 */
public final class TextUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private TextUtil() {
    }

    public static String color(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        // Convert HEX codes first, then the classic '&' codes.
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
