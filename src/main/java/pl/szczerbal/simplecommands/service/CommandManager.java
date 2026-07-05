package pl.szczerbal.simplecommands.service;

import org.bukkit.plugin.Plugin;
import pl.szczerbal.simplecommands.command.dynamic.CommandRegistry;
import pl.szczerbal.simplecommands.config.CommandRepository;
import pl.szczerbal.simplecommands.execution.CooldownManager;
import pl.szczerbal.simplecommands.model.CustomCommand;

import java.util.Collection;
import java.util.Optional;

/**
 * High-level facade over the repository, the command registry and the cooldowns.
 *
 * <p>The admin sub-commands (create/delete/edit/list/reload/info) operate solely on this
 * class and don't need to know the details of persistence or registration in the
 * CommandMap. This simplifies them and centralizes consistency (e.g. saving to file +
 * registration always happen together).
 */
public final class CommandManager {

    private final Plugin plugin;
    private final CommandRepository repository;
    private final CommandRegistry registry;
    private final CooldownManager cooldownManager;

    public CommandManager(Plugin plugin,
                          CommandRepository repository,
                          CommandRegistry registry,
                          CooldownManager cooldownManager) {
        this.plugin = plugin;
        this.repository = repository;
        this.registry = registry;
        this.cooldownManager = cooldownManager;
    }

    /**
     * Loads commands from the file and registers them all. Called on startup and reload.
     */
    public void loadAndRegisterAll() {
        // Note: we do NOT clear cooldowns here - a reload should not reset players'
        // active cooldowns. They are cleared only per command when it is edited/deleted
        // (see update/delete).
        registry.unregisterAll();
        repository.load();
        for (CustomCommand command : repository.all()) {
            registry.register(command);
        }
        registry.syncCommandsToPlayers();
    }

    /**
     * Creates a new command: save to file + register on the fly.
     *
     * @return false if a command with that name already exists.
     */
    public boolean create(CustomCommand command) {
        if (repository.exists(command.getName())) {
            return false;
        }
        repository.put(command);
        registry.register(command);
        registry.syncCommandsToPlayers();
        return true;
    }

    /**
     * Deletes a command: from the file, from the registry and clears its cooldowns.
     *
     * @return false if the command did not exist.
     */
    public boolean delete(String name) {
        Optional<CustomCommand> removed = repository.remove(name);
        if (removed.isEmpty()) {
            return false;
        }
        registry.unregister(name);
        cooldownManager.clear(name.toLowerCase());
        registry.syncCommandsToPlayers();
        return true;
    }

    /**
     * Overwrites an existing command with a new definition (editing).
     */
    public void update(CustomCommand command) {
        repository.put(command);
        registry.update(command);
        cooldownManager.clear(command.getName());
        registry.syncCommandsToPlayers();
    }

    public Optional<CustomCommand> get(String name) {
        return repository.get(name);
    }

    public boolean exists(String name) {
        return repository.exists(name);
    }

    public Collection<CustomCommand> all() {
        return repository.all();
    }

    public int size() {
        return repository.size();
    }

    public void unregisterAll() {
        registry.unregisterAll();
        registry.syncCommandsToPlayers();
    }
}
