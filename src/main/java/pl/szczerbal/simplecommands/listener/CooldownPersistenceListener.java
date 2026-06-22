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
 * Zapisuje cooldowny na dysk, gdy gracz opuszcza serwer.
 *
 * <p>Dzięki temu, jeśli serwer padnie między wyjściem gracza a jego ponownym
 * wejściem, cooldown nie przepadnie. Snapshot tworzony jest na głównym wątku
 * (spójny odczyt), a sam zapis pliku trafia do wątku asynchronicznego, by nie
 * blokować logiki serwera.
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
        // Kopia stanu robiona synchronicznie – bezpieczna do zapisu w innym wątku.
        final Map<String, Map<UUID, Long>> snapshot = cooldownManager.snapshot();
        new BukkitRunnable() {
            @Override
            public void run() {
                repository.save(snapshot);
            }
        }.runTaskAsynchronously(plugin);
    }
}
