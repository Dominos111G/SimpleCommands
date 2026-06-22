package pl.szczerbal.simplecommands;

import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import pl.szczerbal.simplecommands.command.SimpleCommandsCommand;
import pl.szczerbal.simplecommands.command.dynamic.CommandRegistry;
import pl.szczerbal.simplecommands.command.sub.CreateSubCommand;
import pl.szczerbal.simplecommands.command.sub.DeleteSubCommand;
import pl.szczerbal.simplecommands.command.sub.EditSubCommand;
import pl.szczerbal.simplecommands.command.sub.InfoSubCommand;
import pl.szczerbal.simplecommands.command.sub.ListSubCommand;
import pl.szczerbal.simplecommands.command.sub.ReloadSubCommand;
import pl.szczerbal.simplecommands.config.CommandRepository;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.execution.CommandExecutorService;
import pl.szczerbal.simplecommands.execution.CooldownManager;
import pl.szczerbal.simplecommands.execution.CooldownRepository;
import pl.szczerbal.simplecommands.listener.CooldownPersistenceListener;
import pl.szczerbal.simplecommands.placeholder.PlaceholderService;
import pl.szczerbal.simplecommands.placeholder.impl.StandardPlaceholders;
import pl.szczerbal.simplecommands.permission.PermissionService;
import pl.szczerbal.simplecommands.service.CommandManager;

/**
 * Punkt wejścia pluginu SimpleCommands.
 *
 * <p>Pełni rolę "composition root" – tworzy i łączy wszystkie zależności (ręczne DI),
 * dzięki czemu poszczególne klasy nie sięgają po globalne singletony i pozostają
 * łatwe do testowania. Sam plugin nie zawiera logiki domenowej.
 */
public final class SimpleCommands extends JavaPlugin {

    private Messages messages;
    private CommandManager commandManager;
    private CooldownManager cooldownManager;
    private CooldownRepository cooldownRepository;

    @Override
    public void onEnable() {
        // 1. Konfiguracja i komunikaty (komunikaty trzymane w osobnym lang.yml)
        saveDefaultConfig();
        this.messages = new Messages();
        this.messages.load(loadLanguageConfig());

        // 2. Placeholdery (rejestrujemy wbudowane; łatwo dodać kolejne)
        PlaceholderService placeholderService = new PlaceholderService();
        placeholderService.registerAll(StandardPlaceholders.all());

        // 3. Usługi pomocnicze
        PermissionService permissionService = new PermissionService();
        this.cooldownManager = new CooldownManager();
        this.cooldownRepository = new CooldownRepository(this);
        CommandExecutorService executorService =
                new CommandExecutorService(permissionService, cooldownManager, placeholderService, messages);

        // 4. Rejestr dynamicznych komend + repozytorium + fasada
        CommandRegistry registry = new CommandRegistry(this, executorService);
        CommandRepository repository = new CommandRepository(this);
        this.commandManager = new CommandManager(this, repository, registry, cooldownManager);

        // 5. Załaduj i zarejestruj komendy użytkownika
        commandManager.loadAndRegisterAll();

        // 6. Odtwórz cooldowny zapisane na dysku (przetrwały restart/wyjście gracza)
        cooldownManager.restore(cooldownRepository.load());

        // 7. Komenda administracyjna /simplecommands (/sc)
        registerAdminCommand();

        // 8. Listener zapisujący cooldowny przy wyjściu gracza
        getServer().getPluginManager().registerEvents(
                new CooldownPersistenceListener(this, cooldownManager, cooldownRepository), this);

        // 9. Informacja o integracjach
        if (permissionService.isLuckPermsPresent()) {
            getLogger().info("Wykryto LuckPerms – tryb uprawnień PERMISSION w pełni wspierany.");
        }
        getLogger().info("SimpleCommands włączony. Załadowano " + commandManager.size() + " komend.");
    }

    @Override
    public void onDisable() {
        // Zapis cooldownów synchronicznie – przy wyłączaniu nie można już planować
        // zadań asynchronicznych.
        if (cooldownManager != null && cooldownRepository != null) {
            cooldownRepository.save(cooldownManager.snapshot());
        }
        // Czyste wyrejestrowanie, by po przeładowaniu pluginu nie zostawały "duchy".
        if (commandManager != null) {
            commandManager.unregisterAll();
        }
    }

    private void registerAdminCommand() {
        SimpleCommandsCommand root = new SimpleCommandsCommand(messages);
        root.register(new CreateSubCommand(commandManager, messages));
        root.register(new DeleteSubCommand(commandManager, messages));
        root.register(new EditSubCommand(commandManager, messages));
        root.register(new ListSubCommand(commandManager, messages));
        root.register(new InfoSubCommand(commandManager, messages));
        root.register(new ReloadSubCommand(this, commandManager, messages));

        PluginCommand command = getCommand("simplecommands");
        if (command == null) {
            getLogger().severe("Nie znaleziono komendy 'simplecommands' w plugin.yml!");
            return;
        }
        command.setExecutor(root);
        command.setTabCompleter(root);
    }

    /**
     * Przeładowuje config.yml oraz komunikaty z lang.yml.
     * Komendy przeładowuje {@link CommandManager}.
     */
    public void reloadAllConfig() {
        reloadConfig();
        messages.load(loadLanguageConfig());
    }

    /**
     * Wczytuje plik lang.yml (kopiuje domyślny z JAR-a przy pierwszym uruchomieniu).
     * Komunikaty są celowo oddzielone od config.yml, by ułatwić tłumaczenia.
     */
    private FileConfiguration loadLanguageConfig() {
        File langFile = new File(getDataFolder(), "lang.yml");
        if (!langFile.exists()) {
            saveResource("lang.yml", false);
        }
        return YamlConfiguration.loadConfiguration(langFile);
    }

    public Messages getMessages() {
        return messages;
    }

    public CommandManager getCommandManager() {
        return commandManager;
    }
}
