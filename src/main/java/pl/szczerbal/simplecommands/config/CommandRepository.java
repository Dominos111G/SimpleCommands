package pl.szczerbal.simplecommands.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.model.ExecuteAs;
import pl.szczerbal.simplecommands.permission.PermissionMode;
import pl.szczerbal.simplecommands.util.TimeUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Źródło prawdy dla zdefiniowanych komend – ładowanie i zapisywanie {@code commands.yml}
 * oraz przechowywanie ich w pamięci.
 *
 * <p>Odpowiada wyłącznie za persystencję i dostęp do danych (Single Responsibility).
 * Nie wykonuje komend ani nie rejestruje ich w serwerze – tym zajmują się inne klasy.
 * Mapowanie YAML <-> {@link CustomCommand} jest w pełni odseparowane tutaj, więc
 * zmiana formatu pliku nie wpływa na resztę kodu.
 */
public final class CommandRepository {

    private final Plugin plugin;
    private final File file;
    // LinkedHashMap zachowuje kolejność, w jakiej komendy były zapisane.
    private final Map<String, CustomCommand> commands = new LinkedHashMap<>();

    public CommandRepository(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "commands.yml");
    }

    /**
     * Ładuje wszystkie komendy z pliku do pamięci. Tworzy plik z przykładem,
     * jeśli nie istnieje.
     */
    public void load() {
        commands.clear();

        if (!file.exists()) {
            plugin.saveResource("commands.yml", false);
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("commands");
        if (root == null) {
            plugin.getLogger().info("Brak sekcji 'commands' w commands.yml – startuję bez komend.");
            return;
        }

        for (String name : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(name);
            if (section == null) {
                continue;
            }
            try {
                CustomCommand command = deserialize(name, section);
                commands.put(command.getName(), command);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING,
                        "Pominięto błędnie skonfigurowaną komendę '" + name + "': " + ex.getMessage());
            }
        }
        plugin.getLogger().info("Załadowano " + commands.size() + " komend.");
    }

    /**
     * Zapisuje aktualny stan pamięci do pliku commands.yml.
     */
    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (CustomCommand command : commands.values()) {
            serialize(yaml, command);
        }
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Nie udało się zapisać commands.yml", ex);
        }
    }

    // ------------------------------------------------------------------
    // Dostęp do danych
    // ------------------------------------------------------------------

    public Optional<CustomCommand> get(String name) {
        return Optional.ofNullable(commands.get(name.toLowerCase(Locale.ROOT)));
    }

    public boolean exists(String name) {
        return commands.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public Collection<CustomCommand> all() {
        return new ArrayList<>(commands.values());
    }

    public int size() {
        return commands.size();
    }

    /**
     * Dodaje lub nadpisuje komendę i natychmiast zapisuje do pliku.
     */
    public void put(CustomCommand command) {
        commands.put(command.getName(), command);
        save();
    }

    /**
     * Usuwa komendę i zapisuje. @return usunięta komenda lub pusty Optional.
     */
    public Optional<CustomCommand> remove(String name) {
        CustomCommand removed = commands.remove(name.toLowerCase(Locale.ROOT));
        if (removed != null) {
            save();
        }
        return Optional.ofNullable(removed);
    }

    // ------------------------------------------------------------------
    // Mapowanie YAML <-> model
    // ------------------------------------------------------------------

    private CustomCommand deserialize(String name, ConfigurationSection s) {
        return CustomCommand.builder(name)
                .enabled(s.getBoolean("enabled", true))
                .description(s.getString("description", ""))
                .permissionMode(PermissionMode.fromString(s.getString("permission-mode", "PERMISSION")))
                .permission(s.getString("permission", "simplecommands.cmd." + name.toLowerCase(Locale.ROOT)))
                .aliases(s.getStringList("aliases"))
                .cooldownSeconds(s.getLong("cooldown", 0))
                .executeAs(ExecuteAs.fromString(s.getString("execute-as", "PLAYER")))
                .commands(s.getStringList("commands"))
                .message(s.getString("message", ""))
                .availableFrom(TimeUtil.parse(s.getString("available-from", "")))
                .availableUntil(TimeUtil.parse(s.getString("available-until", "")))
                .build();
    }

    private void serialize(YamlConfiguration yaml, CustomCommand c) {
        String base = "commands." + c.getName() + ".";
        yaml.set(base + "enabled", c.isEnabled());
        yaml.set(base + "description", c.getDescription());
        yaml.set(base + "permission-mode", c.getPermissionMode().name());
        yaml.set(base + "permission", c.getPermission());
        yaml.set(base + "aliases", new ArrayList<>(c.getAliases()));
        yaml.set(base + "cooldown", c.getCooldownSeconds());
        yaml.set(base + "execute-as", c.getExecuteAs().name());
        yaml.set(base + "commands", new ArrayList<>(c.getCommands()));
        yaml.set(base + "message", c.getMessage());
        if (c.getAvailableFrom() > 0) {
            yaml.set(base + "available-from", TimeUtil.format(c.getAvailableFrom()));
        }
        if (c.getAvailableUntil() > 0) {
            yaml.set(base + "available-until", TimeUtil.format(c.getAvailableUntil()));
        }
    }
}
