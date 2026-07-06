package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.service.CommandManager;
import pl.szczerbal.simplecommands.util.TextUtil;
import pl.szczerbal.simplecommands.util.TimeUtil;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@code /sc info <name>} - displays the full configuration of the chosen command.
 */
public final class InfoSubCommand implements SubCommand {

    private final CommandManager manager;
    private final Messages messages;

    public InfoSubCommand(CommandManager manager, Messages messages) {
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "info";
    }

    @Override
    public String permission() {
        return "simplecommands.admin.info";
    }

    @Override
    public String description() {
        return "Show details of a command.";
    }

    @Override
    public String usage() {
        return "info <name>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(messages.getPrefix() + TextUtil.color("&cUsage: /sc info <name>"));
            return;
        }
        Optional<CustomCommand> opt = manager.get(args[0]);
        if (opt.isEmpty()) {
            messages.send(sender, "not-found", "name", args[0]);
            return;
        }
        CustomCommand c = opt.get();
        line(sender, "&7=== &b/" + c.getName() + " &7===");
        line(sender, "&7Enabled: " + (c.isEnabled() ? "&ayes" : "&cno"));
        line(sender, "&7Description: &f" + c.getDescription());
        line(sender, "&7Permission mode: &f" + c.getPermissionMode());
        line(sender, "&7Permission: &f" + c.getPermission());
        line(sender, "&7Aliases: &f" + (c.getAliases().isEmpty() ? "none" : String.join(", ", c.getAliases())));
        line(sender, "&7Cooldown: &f" + c.getCooldownSeconds() + "s");
        line(sender, "&7Executes as: &f" + c.getExecuteAs());
        if (c.hasTimeWindow()) {
            line(sender, "&7Available from: &f" + orNone(TimeUtil.format(c.getAvailableFrom())));
            line(sender, "&7Available until: &f" + orNone(TimeUtil.format(c.getAvailableUntil())));
        }
        if (!c.getSoundBefore().isBlank()) {
            line(sender, "&7Sound before: &f" + c.getSoundBefore());
        }
        if (!c.getSoundAfter().isBlank()) {
            line(sender, "&7Sound after: &f" + c.getSoundAfter());
        }
        if (c.getDelaySeconds() > 0) {
            line(sender, "&7Delay: &f" + c.getDelaySeconds() + "s");
            line(sender, "&7Delay message: &f" + c.getDelayMessage());
            line(sender, "&7Delay freeze: " + (c.isDelayFreeze() ? "&ayes" : "&cno"));
        }
        line(sender, "&7Commands:");
        List<String> cmds = c.getCommands();
        for (int i = 0; i < cmds.size(); i++) {
            line(sender, "&8 " + (i + 1) + ". &f" + cmds.get(i));
        }
        line(sender, "&7Message: &f" + c.getMessage());
        if (c.hasArgs()) {
            line(sender, "&7Args:");
            for (Map.Entry<String, List<String>> entry : c.getArgs().entrySet()) {
                line(sender, "&8 &b" + entry.getKey() + "&8:");
                List<String> argCmds = entry.getValue();
                for (int i = 0; i < argCmds.size(); i++) {
                    line(sender, "&8   " + (i + 1) + ". &f" + argCmds.get(i));
                }
            }
        }
    }

    private String orNone(String s) {
        return s == null || s.isBlank() ? "none" : s;
    }

    private void line(CommandSender sender, String text) {
        sender.sendMessage(TextUtil.color(text));
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return manager.all().stream().map(CustomCommand::getName).toList();
        }
        return List.of();
    }
}
