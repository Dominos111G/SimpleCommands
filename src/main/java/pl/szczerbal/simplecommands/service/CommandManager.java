package pl.szczerbal.simplecommands.service;

import org.bukkit.plugin.Plugin;
import pl.szczerbal.simplecommands.command.dynamic.CommandRegistry;
import pl.szczerbal.simplecommands.config.CommandRepository;
import pl.szczerbal.simplecommands.execution.CooldownManager;
import pl.szczerbal.simplecommands.model.CustomCommand;

import java.util.Collection;
import java.util.Optional;

/**
 * Fasada wysokiego poziomu nad repozytorium, rejestrem komend i cooldownami.
 *
 * <p>Podkomendy administracyjne (create/delete/edit/list/reload/info) operują wyłącznie
 * na tej klasie i nie muszą znać szczegółów persystencji ani rejestracji w CommandMap.
 * To upraszcza je i centralizuje spójność (np. zapis do pliku + rejestracja zawsze idą w parze).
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
     * Wczytuje komendy z pliku i rejestruje je wszystkie. Wołane przy starcie i reloadzie.
     */
    public void loadAndRegisterAll() {
        // Uwaga: NIE czyścimy tu cooldownów – reload nie powinien resetować
        // aktywnych cooldownów graczy. Czyszczone są tylko per komenda przy
        // jej edycji/usunięciu (patrz update/delete).
        registry.unregisterAll();
        repository.load();
        for (CustomCommand command : repository.all()) {
            registry.register(command);
        }
        registry.syncCommandsToPlayers();
    }

    /**
     * Tworzy nową komendę: zapis do pliku + rejestracja w locie.
     *
     * @return false jeśli komenda o tej nazwie już istnieje.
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
     * Usuwa komendę: z pliku, z rejestru i czyści jej cooldowny.
     *
     * @return false jeśli komenda nie istniała.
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
     * Nadpisuje istniejącą komendę nową definicją (edycja).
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
