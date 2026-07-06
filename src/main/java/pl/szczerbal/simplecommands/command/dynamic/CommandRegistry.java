package pl.szczerbal.simplecommands.command.dynamic;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import pl.szczerbal.simplecommands.execution.CommandExecutorService;
import pl.szczerbal.simplecommands.model.CustomCommand;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Registers and unregisters user commands directly in the server's {@link CommandMap} -
 * this is the mechanism that enables commands like {@code /spawn} without a subcommand.
 *
 * <p>We use {@code Server#getCommandMap()} and {@code CommandMap#getKnownCommands()}
 * exposed by Paper. These are stable across the whole 1.20-1.21 range, so a single JAR
 * works on many versions without reflecting into CraftBukkit's private fields.
 *
 * <p>The class ensures clean unregistration (command + all aliases + entries with the
 * fallback prefix) so that {@code reload} doesn't leave "ghosts" in the command map.
 */
public final class CommandRegistry {

    /** Fallback prefix - Bukkit also registers the /simplecommands:name variant under it. */
    private static final String FALLBACK_PREFIX = "simplecommands";

    private final Plugin plugin;
    private final CommandExecutorService executorService;
    private final CommandMap commandMap;

    // Command name -> the registered object, so we can later remove/update it.
    private final Map<String, DynamicCommand> registered = new HashMap<>();

    public CommandRegistry(Plugin plugin, CommandExecutorService executorService) {
        this.plugin = plugin;
        this.executorService = executorService;
        this.commandMap = Bukkit.getServer().getCommandMap();
    }

    /**
     * Registers a single command. If a command with this name was already registered by
     * us, it is removed first (idempotent).
     *
     * <p>We forcefully override any existing command with the same name (e.g. vanilla /spawn,
     * Essentials /spawn) by putting directly into the known commands map. Without this,
     * Bukkit would only register ours under the fallback prefix (simplecommands:spawn).
     */
    public void register(CustomCommand definition) {
        unregister(definition.getName());

        DynamicCommand command = new DynamicCommand(definition, executorService);
        commandMap.register(FALLBACK_PREFIX, command);

        Map<String, Command> known = commandMap.getKnownCommands();
        known.put(definition.getName().toLowerCase(), command);
        for (String alias : command.getAliases()) {
            known.put(alias.toLowerCase(), command);
        }

        registered.put(definition.getName(), command);
    }

    /**
     * Unregisters a command along with its aliases and fallback-prefixed variants.
     */
    public void unregister(String name) {
        DynamicCommand existing = registered.remove(name.toLowerCase());
        if (existing == null) {
            return;
        }
        try {
            Map<String, Command> known = commandMap.getKnownCommands();
            // Remove every entry pointing to OUR command object (main name, aliases and
            // the "fallback:name" variants).
            known.values().removeIf(cmd -> cmd == existing);
            existing.unregister(commandMap);
        } catch (Throwable t) {
            plugin.getLogger().log(Level.WARNING, "Failed to cleanly unregister /" + name, t);
        }
    }

    /**
     * Updates the definition of an already-registered command. If the aliases changed, it
     * performs a full re-registration so the command map stays consistent.
     */
    public void update(CustomCommand definition) {
        DynamicCommand existing = registered.get(definition.getName());
        if (existing == null) {
            register(definition);
            return;
        }
        boolean aliasesChanged = !existing.getDefinition().getAliases().equals(definition.getAliases());
        if (aliasesChanged) {
            register(definition); // register() unregisters the old version first
        } else {
            existing.updateDefinition(definition);
        }
    }

    /**
     * Unregisters all commands managed by the plugin (e.g. on reload/disable).
     */
    public void unregisterAll() {
        for (String name : new HashMap<>(registered).keySet()) {
            unregister(name);
        }
        registered.clear();
    }

    /**
     * Notifies players' clients about the command list change so tab-completion works.
     * Call after a batch of (un)registrations.
     */
    public void syncCommandsToPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                player.updateCommands();
            } catch (Throwable ignored) {
                // updateCommands() may not exist on very old versions - ignore.
            }
        }
    }
}
