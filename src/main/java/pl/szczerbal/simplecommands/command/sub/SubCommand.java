package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

/**
 * A single admin sub-command, e.g. {@code /sc create}.
 *
 * <p>Each sub-command is its own class (Single Responsibility), and adding a new one
 * comes down to implementing this interface and registering it in the main command -
 * without modifying the existing ones (Open/Closed).
 */
public interface SubCommand {

    /** @return the sub-command name, e.g. "create". */
    String name();

    /** @return the permission required to use the sub-command. */
    String permission();

    /** @return a short description shown in /sc help. */
    String description();

    /** @return the usage, e.g. "create <name> <command...>". */
    String usage();

    /**
     * Runs the sub-command.
     *
     * @param sender the sender
     * @param args   the arguments WITHOUT the sub-command name (i.e. what comes after /sc create)
     */
    void execute(CommandSender sender, String[] args);

    /**
     * Tab-completion suggestions for this sub-command's arguments.
     */
    default List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
