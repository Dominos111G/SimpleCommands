package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.service.CommandManager;

import java.util.List;
import java.util.Locale;

/**
 * {@code /sc create <nazwa> <komenda do wykonania...>}
 *
 * <p>Tworzy nową komendę z rozsądnymi domyślnymi ustawieniami. Wszystko po nazwie jest
 * traktowane jako pojedyncza komenda do wykonania – kolejne komendy można dodać przez
 * {@code /sc edit <nazwa> addcommand ...}.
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
        return "Tworzy nową komendę.";
    }

    @Override
    public String usage() {
        return "create <nazwa> <komenda do wykonania...>";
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

        // Wszystko po nazwie = pierwsza komenda do wykonania.
        String commandLine = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));

        CustomCommand command = CustomCommand.builder(name)
                .description("Komenda utworzona w grze.")
                .permission("simplecommands.cmd." + name)
                .commands(List.of(commandLine))
                .message("&aWykonano komendę.")
                .build();

        if (manager.create(command)) {
            messages.send(sender, "create-success", "name", name);
        } else {
            messages.send(sender, "create-exists", "name", name);
        }
    }
}
