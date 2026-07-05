package pl.szczerbal.simplecommands.execution;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cooldown manager keyed by (command, player).
 *
 * <p>Stores the moment (epoch millis) until which a given player cannot use a given
 * command again. The console is not subject to cooldowns. The logic is in memory, but
 * the state can be exported ({@link #snapshot()}) and restored ({@link #restore(Map)}),
 * which lets {@code CooldownRepository} persist cooldowns to disk - so they survive a
 * player logout and a server restart.
 */
public final class CooldownManager {

    // key: command name -> (player UUID -> epoch millis of cooldown end)
    private final Map<String, Map<UUID, Long>> cooldowns = new ConcurrentHashMap<>();

    /**
     * @return remaining cooldown time in seconds (rounded up),
     *         or 0 if the player can use the command.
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
            // Entry expired - clean it up while we're reading it.
            perPlayer.remove(playerId);
            return 0;
        }
        return (remainingMs + 999) / 1000;
    }

    /**
     * Sets a cooldown for the player for the given number of seconds.
     */
    public void apply(String commandName, UUID playerId, long seconds) {
        if (seconds <= 0) {
            return;
        }
        long until = System.currentTimeMillis() + seconds * 1000L;
        cooldowns.computeIfAbsent(commandName, k -> new ConcurrentHashMap<>()).put(playerId, until);
    }

    /**
     * Removes all cooldowns of a given command (e.g. after it is edited/deleted).
     */
    public void clear(String commandName) {
        cooldowns.remove(commandName);
    }

    public void clearAll() {
        cooldowns.clear();
    }

    /**
     * @return a copy of the current, not-yet-expired cooldowns - safe to save
     *         (e.g. on an async thread), because it shares no structures with the
     *         working map.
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
     * Loads cooldowns from an external source, skipping any that have already expired.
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
