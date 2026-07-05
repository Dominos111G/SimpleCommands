package pl.szczerbal.simplecommands.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import pl.szczerbal.simplecommands.execution.CooldownManager;
import pl.szczerbal.simplecommands.execution.CooldownRepository;

import java.util.Map;
import java.util.UUID;

/**
 * Persists cooldowns to disk when a player leaves the server.
 *
 * <p>This way, if the server crashes between a player leaving and rejoining, their
 * cooldown is not lost. The snapshot is taken on the main thread (consistent read),
 * while the file write itself is offloaded to an async thread so it doesn't block the
 * server logic.
 */
public final class CooldownPersistenceListener implements Listener {

    private final Plugin plugin;
    private final CooldownManager cooldownManager;
    private final CooldownRepository repository;

    public CooldownPersistenceListener(Plugin plugin,
                                       CooldownManager cooldownManager,
                                       CooldownRepository repository) {
        this.plugin = plugin;
        this.cooldownManager = cooldownManager;
        this.repository = repository;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Copy of the state taken synchronously - safe to write on another thread.
        final Map<String, Map<UUID, Long>> snapshot = cooldownManager.snapshot();
        new BukkitRunnable() {
            @Override
            public void run() {
                repository.save(snapshot);
            }
        }.runTaskAsynchronously(plugin);
    }
}
