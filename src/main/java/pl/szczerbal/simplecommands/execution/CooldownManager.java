package pl.szczerbal.simplecommands.execution;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Menedżer cooldownów per (komenda, gracz).
 *
 * <p>Przechowuje moment (epoch millis), do którego dany gracz nie może ponownie użyć
 * danej komendy. Konsola nie podlega cooldownom. Logika jest w pamięci, ale stan można
 * wyeksportować ({@link #snapshot()}) i odtworzyć ({@link #restore(Map)}), dzięki czemu
 * {@code CooldownRepository} zapisuje cooldowny na dysk – przetrwają wyjście gracza
 * oraz restart serwera.
 */
public final class CooldownManager {

    // klucz: nazwa komendy -> (UUID gracza -> epoch millis końca cooldownu)
    private final Map<String, Map<UUID, Long>> cooldowns = new ConcurrentHashMap<>();

    /**
     * @return pozostały czas cooldownu w sekundach (zaokrąglony w górę),
     *         lub 0 jeśli gracz może użyć komendy.
     */
    public long getRemainingSeconds(String commandName, UUID playerId) {
        Map<UUID, Long> perPlayer = cooldowns.get(commandName);
        if (perPlayer == null) {
            return 0;
        }
        Long until = perPlayer.get(playerId);
        if (until == null) {
            return 0;
        }
        long remainingMs = until - System.currentTimeMillis();
        if (remainingMs <= 0) {
            // Wpis wygasł – sprzątamy go przy okazji odczytu.
            perPlayer.remove(playerId);
            return 0;
        }
        return (remainingMs + 999) / 1000;
    }

    /**
     * Ustawia cooldown dla gracza na podaną liczbę sekund.
     */
    public void apply(String commandName, UUID playerId, long seconds) {
        if (seconds <= 0) {
            return;
        }
        long until = System.currentTimeMillis() + seconds * 1000L;
        cooldowns.computeIfAbsent(commandName, k -> new ConcurrentHashMap<>()).put(playerId, until);
    }

    /**
     * Usuwa wszystkie cooldowny danej komendy (np. po jej edycji/usunięciu).
     */
    public void clear(String commandName) {
        cooldowns.remove(commandName);
    }

    public void clearAll() {
        cooldowns.clear();
    }

    /**
     * @return kopia aktualnych, jeszcze NIEwygasłych cooldownów – bezpieczna do zapisu
     *         (np. w wątku asynchronicznym), bo nie współdzieli struktur z mapą roboczą.
     */
    public Map<String, Map<UUID, Long>> snapshot() {
        long now = System.currentTimeMillis();
        Map<String, Map<UUID, Long>> copy = new HashMap<>();
        cooldowns.forEach((command, perPlayer) -> {
            Map<UUID, Long> inner = new HashMap<>();
            perPlayer.forEach((uuid, until) -> {
                if (until > now) {
                    inner.put(uuid, until);
                }
            });
            if (!inner.isEmpty()) {
                copy.put(command, inner);
            }
        });
        return copy;
    }

    /**
     * Wczytuje cooldowny z zewnętrznego źródła, pomijając te już wygasłe.
     */
    public void restore(Map<String, Map<UUID, Long>> data) {
        long now = System.currentTimeMillis();
        data.forEach((command, perPlayer) -> perPlayer.forEach((uuid, until) -> {
            if (until > now) {
                cooldowns.computeIfAbsent(command, k -> new ConcurrentHashMap<>()).put(uuid, until);
            }
        }));
    }
}
