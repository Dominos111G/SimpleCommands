package pl.szczerbal.simplecommands.config;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import pl.szczerbal.simplecommands.util.TextUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Wszystkie komunikaty pluginu w jednym miejscu, ładowane z config.yml.
 *
 * <p>Centralizacja tekstów ułatwia tłumaczenie i utrzymanie. Każdy komunikat może
 * zawierać kody kolorów ({@code &a}, {@code &#RRGGBB}) oraz proste zmienne
 * {@code %nazwa%}, podstawiane metodą {@link #format}.
 */
public final class Messages {

    private final Map<String, String> messages = new HashMap<>();
    private String prefix = "";

    /**
     * Wczytuje komunikaty z sekcji "messages" w konfiguracji. Brakujące klucze
     * uzupełniane są wartościami domyślnymi, więc plugin nigdy nie wyświetli "null".
     */
    public void load(FileConfiguration config) {
        messages.clear();
        Map<String, String> defaults = defaults();
        prefix = config.getString("prefix", "&8[&bSimpleCommands&8] ");

        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            String value = config.getString("messages." + entry.getKey(), entry.getValue());
            messages.put(entry.getKey(), value);
        }
    }

    public String raw(String key) {
        return messages.getOrDefault(key, "&c[brak komunikatu: " + key + "]");
    }

    /**
     * Zwraca sformatowany komunikat: prefiks + kolory + podstawione zmienne {@code %x%}.
     *
     * @param replacements pary klucz, wartość, klucz, wartość, ...
     */
    public String format(String key, String... replacements) {
        String text = raw(key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace("%" + replacements[i] + "%", replacements[i + 1]);
        }
        return TextUtil.color(prefix + text);
    }

    public void send(CommandSender sender, String key, String... replacements) {
        sender.sendMessage(format(key, replacements));
    }

    public String getPrefix() {
        return TextUtil.color(prefix);
    }

    private static Map<String, String> defaults() {
        Map<String, String> m = new HashMap<>();
        m.put("no-permission", "&cYou don't have permission to use this command.");
        m.put("player-only", "&cThis command can only be used by a player.");
        m.put("cooldown", "&cPlease wait &e%seconds%s &cbefore using this again.");
        m.put("command-disabled", "&cThis command is currently disabled.");
        m.put("command-not-available-yet", "&cThis command is not available yet.");
        m.put("command-expired", "&cThis command's availability period has ended.");

        m.put("reload-success", "&aConfiguration reloaded. Loaded &e%count% &acommands.");
        m.put("create-success", "&aCreated command &e/%name%&a.");
        m.put("create-exists", "&cCommand &e%name% &calready exists.");
        m.put("create-usage", "&cUsage: &e/sc create <name> <command to run...>");
        m.put("delete-success", "&aDeleted command &e/%name%&a.");
        m.put("delete-not-found", "&cCommand &e%name% &cdoes not exist.");
        m.put("edit-usage", "&cUsage: &e/sc edit <name> <field> <value...>");
        m.put("edit-success", "&aChanged field &e%field% &aof command &e/%name%&a.");
        m.put("edit-unknown-field", "&cUnknown field: &e%field%&c. Available: &7%fields%");
        m.put("not-found", "&cCommand &e%name% &cdoes not exist.");
        m.put("list-header", "&7Defined commands (&e%count%&7):");
        m.put("list-entry", "&8- &e/%name% &7(%status%&7) &8» &7%description%");
        m.put("list-empty", "&7No commands defined yet. Create your first one: &e/sc create");
        m.put("status-enabled", "&aenabled");
        m.put("status-disabled", "&cdisabled");
        m.put("unknown-subcommand", "&cUnknown subcommand. Use &e/sc help&c.");
        return m;
    }
}
