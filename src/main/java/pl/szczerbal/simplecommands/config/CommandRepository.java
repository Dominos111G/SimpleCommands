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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Source of truth for the defined commands - loading and saving {@code commands.yml}
 * and keeping them in memory.
 *
 * <p>Responsible only for persistence and data access (Single Responsibility). It does
 * not execute commands or register them on the server - other classes handle that.
 * The YAML <-> {@link CustomCommand} mapping is fully isolated here, so changing the file
 * format doesn't affect the rest of the code.
 */
public final class CommandRepository {

    private final Plugin plugin;
    private final File file;
    // LinkedHashMap preserves the order in which the commands were saved.
    private final Map<String, CustomCommand> commands = new LinkedHashMap<>();

    public CommandRepository(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "commands.yml");
    }

    /**
     * Loads all commands from the file into memory. Creates the file with an example if
     * it does not exist.
     */
    public void load() {
        commands.clear();

        if (!file.exists()) {
            plugin.saveResource("commands.yml", false);
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("commands");
        if (root == null) {
            plugin.getLogger().info("No 'commands' section in commands.yml - starting with no commands.");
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
                        "Skipped misconfigured command '" + name + "': " + ex.getMessage());
            }
        }
        plugin.getLogger().info("Loaded " + commands.size() + " commands.");
    }

    /**
     * Saves the current in-memory state to the commands.yml file.
     */
    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (CustomCommand command : commands.values()) {
            serialize(yaml, command);
        }
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save commands.yml", ex);
        }
    }

    // ------------------------------------------------------------------
    // Data access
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
     * Adds or overwrites a command and immediately saves to the file.
     */
    public void put(CustomCommand command) {
        commands.put(command.getName(), command);
        save();
    }

    /**
     * Removes a command and saves. @return the removed command or an empty Optional.
     */
    public Optional<CustomCommand> remove(String name) {
        CustomCommand removed = commands.remove(name.toLowerCase(Locale.ROOT));
        if (removed != null) {
            save();
        }
        return Optional.ofNullable(removed);
    }

    // ------------------------------------------------------------------
    // YAML <-> model mapping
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
                .soundBefore(s.getString("sound-before", ""))
                .soundAfter(s.getString("sound-after", ""))
                .delaySeconds(s.getInt("delay", 0))
                .delayMessage(s.getString("delay-message", "&eWait {time}s..."))
                .delayFreeze(s.getBoolean("delay-freeze", false))
                .args(deserializeArgs(s.getConfigurationSection("args")))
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
        if (!c.getSoundBefore().isBlank()) {
            yaml.set(base + "sound-before", c.getSoundBefore());
        }
        if (!c.getSoundAfter().isBlank()) {
            yaml.set(base + "sound-after", c.getSoundAfter());
        }
        if (c.getDelaySeconds() > 0) {
            yaml.set(base + "delay", c.getDelaySeconds());
            yaml.set(base + "delay-message", c.getDelayMessage());
            yaml.set(base + "delay-freeze", c.isDelayFreeze());
        }
        if (c.hasArgs()) {
            for (Map.Entry<String, List<String>> entry : c.getArgs().entrySet()) {
                yaml.set(base + "args." + entry.getKey(), new ArrayList<>(entry.getValue()));
            }
        }
    }

    private Map<String, List<String>> deserializeArgs(ConfigurationSection section) {
        if (section == null) {
            return Collections.emptyMap();
        }
        Map<String, List<String>> args = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            List<String> cmds = section.getStringList(key);
            if (!cmds.isEmpty()) {
                args.put(key.toLowerCase(), cmds);
            }
        }
        return args;
    }
}
