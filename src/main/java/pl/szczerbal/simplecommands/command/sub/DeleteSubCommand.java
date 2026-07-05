package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.service.CommandManager;

import java.util.List;

/**
 * {@code /sc delete <name>} - removes a command from the file and unregisters it from the server.
 */
public final class DeleteSubCommand implements SubCommand {

    private final CommandManager manager;
    private final Messages messages;

    public DeleteSubCommand(CommandManager manager, Messages messages) {
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "delete";
    }

    @Override
    public String permission() {
        return "simplecommands.admin.delete";
    }

    @Override
    public String description() {
        return "Delete an existing command.";
    }

    @Override
    public String usage() {
        return "delete <name>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            messages.send(sender, "delete-not-found", "name", "?");
            return;
        }
        String name = args[0];
        if (manager.delete(name)) {
            messages.send(sender, "delete-success", "name", name);
        } else {
            messages.send(sender, "delete-not-found", "name", name);
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return manager.all().stream().map(c -> c.getName()).toList();
        }
        return List.of();
    }
}
