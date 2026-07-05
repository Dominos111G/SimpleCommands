package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.service.CommandManager;

import java.util.List;
import java.util.Locale;

/**
 * {@code /sc create <name> <command to run...>}
 *
 * <p>Creates a new command with sensible default settings. Everything after the name is
 * treated as a single command to run - more commands can be added later with
 * {@code /sc edit <name> addcommand ...}.
 */
public final class CreateSubCommand implements SubCommand {

    private final CommandManager manager;
    private final Messages messages;

    public CreateSubCommand(CommandManager manager, Messages messages) {
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "create";
    }

    @Override
    public String permission() {
        return "simplecommands.admin.create";
    }

    @Override
    public String description() {
        return "Create a new command.";
    }

    @Override
    public String usage() {
        return "create <name> <command to run...>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            messages.send(sender, "create-usage");
            return;
        }

        String name = args[0].toLowerCase(Locale.ROOT);
        if (manager.exists(name)) {
            messages.send(sender, "create-exists", "name", name);
            return;
        }

        // Everything after the name = the first command to run.
        String commandLine = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));

        CustomCommand command = CustomCommand.builder(name)
                .description("Command created in-game.")
                .permission("simplecommands.cmd." + name)
                .commands(List.of(commandLine))
                .message("&aCommand executed.")
                .build();

        if (manager.create(command)) {
            messages.send(sender, "create-success", "name", name);
        } else {
            messages.send(sender, "create-exists", "name", name);
        }
    }
}
