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
 * Rejestruje i wyrejestrowuje komendy użytkownika bezpośrednio w {@link CommandMap}
 * serwera – to mechanizm pozwalający na komendy typu {@code /spawn} bez podkomendy.
 *
 * <p>Korzystamy z {@code Server#getCommandMap()} oraz {@code CommandMap#getKnownCommands()}
 * udostępnianych przez Paper. Są one stabilne w całym zakresie 1.20–1.21, dzięki czemu
 * jeden JAR działa na wielu wersjach bez refleksji po prywatnych polach CraftBukkit.
 *
 * <p>Klasa pilnuje czystego wyrejestrowania (komenda + wszystkie aliasy + wpisy z
 * prefiksem fallback), aby {@code reload} nie zostawiał "duchów" w mapie komend.
 */
public final class CommandRegistry {

    /** Prefiks fallback – pod nim Bukkit rejestruje też wariant /simplecommands:nazwa. */
    private static final String FALLBACK_PREFIX = "simplecommands";

    private final Plugin plugin;
    private final CommandExecutorService executorService;
    private final CommandMap commandMap;

    // Nazwa komendy -> zarejestrowany obiekt, abyśmy mogli go później usunąć/zaktualizować.
    private final Map<String, DynamicCommand> registered = new HashMap<>();

    public CommandRegistry(Plugin plugin, CommandExecutorService executorService) {
        this.plugin = plugin;
        this.executorService = executorService;
        this.commandMap = Bukkit.getServer().getCommandMap();
    }

    /**
     * Rejestruje pojedynczą komendę. Jeśli komenda o tej nazwie była już zarejestrowana
     * przez nas, najpierw ją usuwa (idempotentnie).
     */
    public void register(CustomCommand definition) {
        unregister(definition.getName());

        DynamicCommand command = new DynamicCommand(definition, executorService);
        commandMap.register(FALLBACK_PREFIX, command);
        registered.put(definition.getName(), command);
    }

    /**
     * Wyrejestrowuje komendę wraz z aliasami i wariantami z prefiksem fallback.
     */
    public void unregister(String name) {
        DynamicCommand existing = registered.remove(name.toLowerCase());
        if (existing == null) {
            return;
        }
        try {
            Map<String, Command> known = commandMap.getKnownCommands();
            // Usuwamy każdy wpis wskazujący na NASZ obiekt komendy (główna nazwa,
            // aliasy oraz warianty "fallback:nazwa").
            known.values().removeIf(cmd -> cmd == existing);
            existing.unregister(commandMap);
        } catch (Throwable t) {
            plugin.getLogger().log(Level.WARNING, "Nie udało się czysto wyrejestrować /" + name, t);
        }
    }

    /**
     * Aktualizuje definicję już zarejestrowanej komendy. Jeśli zmieniły się aliasy,
     * wykonuje pełną ponowną rejestrację, aby mapa komend była spójna.
     */
    public void update(CustomCommand definition) {
        DynamicCommand existing = registered.get(definition.getName());
        if (existing == null) {
            register(definition);
            return;
        }
        boolean aliasesChanged = !existing.getDefinition().getAliases().equals(definition.getAliases());
        if (aliasesChanged) {
            register(definition); // register() najpierw wyrejestrowuje starą wersję
        } else {
            existing.updateDefinition(definition);
        }
    }

    /**
     * Wyrejestrowuje wszystkie komendy zarządzane przez plugin (np. przy reloadzie/wyłączeniu).
     */
    public void unregisterAll() {
        for (String name : new HashMap<>(registered).keySet()) {
            unregister(name);
        }
        registered.clear();
    }

    /**
     * Powiadamia klientów graczy o zmianie listy komend, by działało tab-completion.
     * Wywoływać po serii (un)rejestracji.
     */
    public void syncCommandsToPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                player.updateCommands();
            } catch (Throwable ignored) {
                // updateCommands() może nie istnieć na bardzo starych wersjach – ignorujemy.
            }
        }
    }
}
