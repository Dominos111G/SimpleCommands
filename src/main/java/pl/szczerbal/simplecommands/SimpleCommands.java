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

import org.bstats.bukkit.Metrics;

/**
 * Entry point of the SimpleCommands plugin.
 *
 * <p>Acts as the "composition root": it creates and wires together every dependency
 * (manual DI), so individual classes don't reach for global singletons and stay easy
 * to test. The plugin class itself holds no domain logic.
 */
public final class SimpleCommands extends JavaPlugin {

    private Messages messages;
    private CommandManager commandManager;
    private CooldownManager cooldownManager;
    private CooldownRepository cooldownRepository;

    @Override
    public void onEnable() {
        // ============================================================
        // bStats Configuration
        int pluginId = 35869;
        Metrics metrics = new Metrics(this, pluginId);
        // ============================================================

        // 1. Configuration and messages (messages live in a separate lang.yml)
        saveDefaultConfig();
        this.messages = new Messages();
        this.messages.load(loadLanguageConfig());

        // 2. Placeholders (register the built-in ones; adding more is easy)
        PlaceholderService placeholderService = new PlaceholderService();
        placeholderService.registerAll(StandardPlaceholders.all());

        // 3. Helper services
        PermissionService permissionService = new PermissionService();
        this.cooldownManager = new CooldownManager();
        this.cooldownRepository = new CooldownRepository(this);
        CommandExecutorService executorService =
                new CommandExecutorService(this, permissionService, cooldownManager, placeholderService, messages);

        // Outgoing plugin channel for proxy actions ([server]/[connect] -> Velocity/BungeeCord)
        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

        // 4. Dynamic command registry + repository + facade
        CommandRegistry registry = new CommandRegistry(this, executorService);
        CommandRepository repository = new CommandRepository(this);
        this.commandManager = new CommandManager(this, repository, registry, cooldownManager);

        // 5. Load and register user-defined commands
        commandManager.loadAndRegisterAll();

        // 6. Restore cooldowns saved to disk (survived restart / player logout)
        cooldownManager.restore(cooldownRepository.load());

        // 7. Admin command /simplecommands (/sc)
        registerAdminCommand();

        // 8. Listener that persists cooldowns when a player quits
        getServer().getPluginManager().registerEvents(
                new CooldownPersistenceListener(this, cooldownManager, cooldownRepository), this);

        // 9. Integration info
        if (permissionService.isLuckPermsPresent()) {
            getLogger().info("LuckPerms detected - PERMISSION mode fully supported.");
        }
        getLogger().info("SimpleCommands enabled. Loaded " + commandManager.size() + " commands.");
    }

    @Override
    public void onDisable() {
        // Save cooldowns synchronously - async tasks can no longer be scheduled on disable.
        if (cooldownManager != null && cooldownRepository != null) {
            cooldownRepository.save(cooldownManager.snapshot());
        }
        // Clean unregistration so reloading the plugin doesn't leave "ghost" commands.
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
            getLogger().severe("Command 'simplecommands' not found in plugin.yml!");
            return;
        }
        command.setExecutor(root);
        command.setTabCompleter(root);
    }

    /**
     * Reloads config.yml and the messages from lang.yml.
     * Commands are reloaded by {@link CommandManager}.
     */
    public void reloadAllConfig() {
        reloadConfig();
        messages.load(loadLanguageConfig());
    }

    /**
     * Loads lang.yml (copies the default from the JAR on first run).
     * Messages are deliberately kept out of config.yml to make translations easier.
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
