package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.SimpleCommands;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.service.CommandManager;

/**
 * {@code /sc reload} - reloads config.yml and all commands without restarting the server.
 */
public final class ReloadSubCommand implements SubCommand {

    private final SimpleCommands plugin;
    private final CommandManager manager;
    private final Messages messages;

    public ReloadSubCommand(SimpleCommands plugin, CommandManager manager, Messages messages) {
        this.plugin = plugin;
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public String permission() {
        return "simplecommands.admin.reload";
    }

    @Override
    public String description() {
        return "Reload the configuration and commands.";
    }

    @Override
    public String usage() {
        return "reload";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.reloadAllConfig();           // refreshes config.yml + messages
        manager.loadAndRegisterAll();       // reloads and re-registers commands
        messages.send(sender, "reload-success", "count", String.valueOf(manager.size()));
    }
}
