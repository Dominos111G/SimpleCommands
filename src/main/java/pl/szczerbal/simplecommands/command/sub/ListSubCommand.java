package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.service.CommandManager;

/**
 * {@code /sc list} – wypisuje wszystkie zdefiniowane komendy wraz ze statusem.
 */
public final class ListSubCommand implements SubCommand {

    private final CommandManager manager;
    private final Messages messages;

    public ListSubCommand(CommandManager manager, Messages messages) {
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "list";
    }

    @Override
    public String permission() {
        return "simplecommands.admin.list";
    }

    @Override
    public String description() {
        return "Wyświetla listę komend.";
    }

    @Override
    public String usage() {
        return "list";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (manager.size() == 0) {
            messages.send(sender, "list-empty");
            return;
        }
        messages.send(sender, "list-header", "count", String.valueOf(manager.size()));
        for (CustomCommand c : manager.all()) {
            String status = messages.raw(c.isEnabled() ? "status-enabled" : "status-disabled");
            sender.sendMessage(messages.format("list-entry",
                    "name", c.getName(),
                    "status", status,
                    "description", c.getDescription()));
        }
    }
}
