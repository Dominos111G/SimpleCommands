package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.SimpleCommands;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.service.CommandManager;

/**
 * {@code /sc reload} – przeładowuje config.yml oraz wszystkie komendy bez restartu serwera.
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
        return "Przeładowuje konfigurację i komendy.";
    }

    @Override
    public String usage() {
        return "reload";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.reloadAllConfig();           // odświeża config.yml + komunikaty
        manager.loadAndRegisterAll();       // ponownie ładuje i rejestruje komendy
        messages.send(sender, "reload-success", "count", String.valueOf(manager.size()));
    }
}
