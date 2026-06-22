package pl.szczerbal.simplecommands.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.jetbrains.annotations.NotNull;
import pl.szczerbal.simplecommands.command.sub.SubCommand;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.util.TextUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Główna komenda administracyjna {@code /simplecommands} (alias {@code /sc}).
 *
 * <p>Pełni rolę dispatchera: na podstawie pierwszego argumentu wybiera odpowiednią
 * {@link SubCommand}. Sama nie zawiera logiki podkomend – tylko routing, sprawdzenie
 * uprawnień i pomoc. Nowe podkomendy dodaje się przez {@link #register(SubCommand)}.
 */
public final class SimpleCommandsCommand implements TabExecutor {

    private final Messages messages;
    private final Map<String, SubCommand> subCommands = new LinkedHashMap<>();

    public SimpleCommandsCommand(Messages messages) {
        this.messages = messages;
    }

    public void register(SubCommand subCommand) {
        subCommands.put(subCommand.name().toLowerCase(), subCommand);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        SubCommand sub = subCommands.get(args[0].toLowerCase());
        if (sub == null) {
            messages.send(sender, "unknown-subcommand");
            return true;
        }

        if (!sender.hasPermission(sub.permission())) {
            messages.send(sender, "no-permission");
            return true;
        }

        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        sub.execute(sender, subArgs);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> result = new ArrayList<>();
            for (SubCommand sub : subCommands.values()) {
                if (sender.hasPermission(sub.permission()) && sub.name().startsWith(prefix)) {
                    result.add(sub.name());
                }
            }
            return result;
        }

        SubCommand sub = subCommands.get(args[0].toLowerCase());
        if (sub == null || !sender.hasPermission(sub.permission())) {
            return List.of();
        }
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        List<String> suggestions = sub.tabComplete(sender, subArgs);
        // Filtrowanie po tym, co użytkownik już wpisał.
        String current = subArgs[subArgs.length - 1].toLowerCase();
        return suggestions.stream().filter(s -> s.toLowerCase().startsWith(current)).toList();
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(TextUtil.color("&8&m----------&r " + messages.getPrefix() + "&8&m----------"));
        for (SubCommand sub : subCommands.values()) {
            if (sender.hasPermission(sub.permission())) {
                sender.sendMessage(TextUtil.color("&b/sc " + sub.usage() + " &8- &7" + sub.description()));
            }
        }
    }
}
