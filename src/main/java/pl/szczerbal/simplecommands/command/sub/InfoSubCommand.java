package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.service.CommandManager;
import pl.szczerbal.simplecommands.util.TextUtil;
import pl.szczerbal.simplecommands.util.TimeUtil;

import java.util.List;
import java.util.Optional;

/**
 * {@code /sc info <nazwa>} – wyświetla pełną konfigurację wybranej komendy.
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
        return "Pokazuje szczegóły komendy.";
    }

    @Override
    public String usage() {
        return "info <nazwa>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(messages.getPrefix() + TextUtil.color("&cUżycie: /sc info <nazwa>"));
            return;
        }
        Optional<CustomCommand> opt = manager.get(args[0]);
        if (opt.isEmpty()) {
            messages.send(sender, "not-found", "name", args[0]);
            return;
        }
        CustomCommand c = opt.get();
        line(sender, "&7=== &b/" + c.getName() + " &7===");
        line(sender, "&7Włączona: " + (c.isEnabled() ? "&atak" : "&cnie"));
        line(sender, "&7Opis: &f" + c.getDescription());
        line(sender, "&7Tryb uprawnień: &f" + c.getPermissionMode());
        line(sender, "&7Uprawnienie: &f" + c.getPermission());
        line(sender, "&7Aliasy: &f" + (c.getAliases().isEmpty() ? "brak" : String.join(", ", c.getAliases())));
        line(sender, "&7Cooldown: &f" + c.getCooldownSeconds() + "s");
        line(sender, "&7Wykonuje jako: &f" + c.getExecuteAs());
        if (c.hasTimeWindow()) {
            line(sender, "&7Dostępna od: &f" + orNone(TimeUtil.format(c.getAvailableFrom())));
            line(sender, "&7Dostępna do: &f" + orNone(TimeUtil.format(c.getAvailableUntil())));
        }
        line(sender, "&7Komendy:");
        List<String> cmds = c.getCommands();
        for (int i = 0; i < cmds.size(); i++) {
            line(sender, "&8 " + (i + 1) + ". &f" + cmds.get(i));
        }
        line(sender, "&7Wiadomość: &f" + c.getMessage());
    }

    private String orNone(String s) {
        return s == null || s.isBlank() ? "brak" : s;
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
