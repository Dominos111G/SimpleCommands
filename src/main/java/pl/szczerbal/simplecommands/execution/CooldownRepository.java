package pl.szczerbal.simplecommands.execution;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Persistence of cooldowns to the {@code cooldowns.yml} file.
 *
 * <p>Responsible only for reading/writing to disk (Single Responsibility) - the time
 * logic stays in {@link CooldownManager}. This is what makes cooldowns survive a player
 * logout and a server restart.
 *
 * <p>File format:
 * <pre>
 * cooldowns:
 *   spawn:
 *     "550e8400-e29b-41d4-a716-446655440000": 1718900000000
 * </pre>
 */
public final class CooldownRepository {

    private final Plugin plugin;
    private final File file;

    public CooldownRepository(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cooldowns.yml");
    }

    /**
     * Loads saved cooldowns. Corrupted entries (bad UUID) are skipped.
     */
    public Map<String, Map<UUID, Long>> load() {
        Map<String, Map<UUID, Long>> result = new HashMap<>();
        if (!file.exists()) {
            return result;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("cooldowns");
        if (root == null) {
            return result;
        }

        for (String command : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(command);
            if (section == null) {
                continue;
            }
            Map<UUID, Long> perPlayer = new HashMap<>();
            for (String rawUuid : section.getKeys(false)) {
                try {
                    perPlayer.put(UUID.fromString(rawUuid), section.getLong(rawUuid));
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning("Skipped invalid UUID in cooldowns.yml: " + rawUuid);
                }
            }
            if (!perPlayer.isEmpty()) {
                result.put(command, perPlayer);
            }
        }
        return result;
    }

    /**
     * Saves the given cooldown snapshot to the file. Safe to call on an async thread,
     * as long as {@code data} is an unmodified copy.
     */
    public synchronized void save(Map<String, Map<UUID, Long>> data) {
        YamlConfiguration yaml = new YamlConfiguration();
        data.forEach((command, perPlayer) ->
                perPlayer.forEach((uuid, until) ->
                        yaml.set("cooldowns." + command + "." + uuid, until)));
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save cooldowns.yml", ex);
        }
    }
}
