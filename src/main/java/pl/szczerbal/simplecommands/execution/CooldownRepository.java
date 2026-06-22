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
 * Persystencja cooldownów do pliku {@code cooldowns.yml}.
 *
 * <p>Odpowiada wyłącznie za zapis/odczyt na dysk (Single Responsibility) – logikę
 * czasu trzyma {@link CooldownManager}. Dzięki temu cooldowny przeżywają wyjście
 * gracza i restart serwera.
 *
 * <p>Format pliku:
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
     * Wczytuje zapisane cooldowny. Uszkodzone wpisy (zły UUID) są pomijane.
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
                    plugin.getLogger().warning("Pominięto błędny UUID w cooldowns.yml: " + rawUuid);
                }
            }
            if (!perPlayer.isEmpty()) {
                result.put(command, perPlayer);
            }
        }
        return result;
    }

    /**
     * Zapisuje przekazany snapshot cooldownów do pliku. Bezpieczne do wywołania
     * w wątku asynchronicznym, o ile {@code data} to niezmieniana kopia.
     */
    public synchronized void save(Map<String, Map<UUID, Long>> data) {
        YamlConfiguration yaml = new YamlConfiguration();
        data.forEach((command, perPlayer) ->
                perPlayer.forEach((uuid, until) ->
                        yaml.set("cooldowns." + command + "." + uuid, until)));
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Nie udało się zapisać cooldowns.yml", ex);
        }
    }
}
