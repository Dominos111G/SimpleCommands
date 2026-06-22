package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.model.ExecuteAs;
import pl.szczerbal.simplecommands.permission.PermissionMode;
import pl.szczerbal.simplecommands.service.CommandManager;
import pl.szczerbal.simplecommands.util.TimeUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * {@code /sc edit <nazwa> <pole> <wartość...>} – edytuje pojedyncze pole komendy.
 *
 * <p>Obsługiwane pola pokrywają cały model: enabled, description, permission,
 * permission-mode, cooldown, execute-as, message, aliases oraz operacje na liście
 * komend (addcommand/removecommand/setcommand) i oknie czasowym (available-from/until).
 * Po zmianie komenda jest natychmiast zapisywana i przeładowywana w locie.
 */
public final class EditSubCommand implements SubCommand {

    private static final List<String> FIELDS = List.of(
            "enabled", "description", "permission", "permission-mode", "cooldown",
            "execute-as", "message", "aliases", "addcommand", "removecommand",
            "setcommand", "available-from", "available-until"
    );

    private final CommandManager manager;
    private final Messages messages;

    public EditSubCommand(CommandManager manager, Messages messages) {
        this.manager = manager;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "edit";
    }

    @Override
    public String permission() {
        return "simplecommands.admin.edit";
    }

    @Override
    public String description() {
        return "Edytuje pole istniejącej komendy.";
    }

    @Override
    public String usage() {
        return "edit <nazwa> <pole> <wartość...>";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length < 3) {
            messages.send(sender, "edit-usage");
            return;
        }

        String name = args[0];
        Optional<CustomCommand> opt = manager.get(name);
        if (opt.isEmpty()) {
            messages.send(sender, "not-found", "name", name);
            return;
        }

        String field = args[1].toLowerCase();
        String value = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        CustomCommand current = opt.get();
        CustomCommand.Builder builder = current.toBuilder();

        try {
            applyField(builder, current, field, value);
        } catch (UnknownFieldException ex) {
            messages.send(sender, "edit-unknown-field", "field", field, "fields", String.join(", ", FIELDS));
            return;
        } catch (IllegalArgumentException ex) {
            sender.sendMessage(messages.format("edit-usage") + " §c(" + ex.getMessage() + ")");
            return;
        }

        manager.update(builder.build());
        messages.send(sender, "edit-success", "field", field, "name", name);
    }

    private void applyField(CustomCommand.Builder builder, CustomCommand current, String field, String value) {
        switch (field) {
            case "enabled" -> builder.enabled(Boolean.parseBoolean(value));
            case "description" -> builder.description(value);
            case "permission" -> builder.permission(value);
            case "permission-mode" -> builder.permissionMode(PermissionMode.fromString(value));
            case "cooldown" -> builder.cooldownSeconds(parseLong(value));
            case "execute-as" -> builder.executeAs(ExecuteAs.fromString(value));
            case "message" -> builder.message(value);
            case "aliases" -> builder.aliases(parseAliases(value));
            case "addcommand" -> {
                List<String> list = new ArrayList<>(current.getCommands());
                list.add(value);
                builder.commands(list);
            }
            case "removecommand" -> {
                List<String> list = new ArrayList<>(current.getCommands());
                int idx = (int) parseLong(value) - 1; // użytkownik liczy od 1
                if (idx < 0 || idx >= list.size()) {
                    throw new IllegalArgumentException("nieprawidłowy numer komendy");
                }
                list.remove(idx);
                builder.commands(list);
            }
            case "setcommand" -> {
                // setcommand <index> <komenda...>
                String[] parts = value.split(" ", 2);
                if (parts.length < 2) {
                    throw new IllegalArgumentException("użycie: setcommand <numer> <komenda>");
                }
                List<String> list = new ArrayList<>(current.getCommands());
                int idx = Integer.parseInt(parts[0]) - 1;
                if (idx < 0 || idx >= list.size()) {
                    throw new IllegalArgumentException("nieprawidłowy numer komendy");
                }
                list.set(idx, parts[1]);
                builder.commands(list);
            }
            case "available-from" -> builder.availableFrom(parseTime(value));
            case "available-until" -> builder.availableUntil(parseTime(value));
            default -> throw new UnknownFieldException();
        }
    }

    private long parseTime(String value) {
        // "none"/"-" czyści okno czasowe.
        if (value.equalsIgnoreCase("none") || value.equals("-")) {
            return 0;
        }
        long parsed = TimeUtil.parse(value);
        if (parsed == 0) {
            throw new IllegalArgumentException("format daty: yyyy-MM-dd HH:mm lub 'none'");
        }
        return parsed;
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("oczekiwano liczby");
        }
    }

    private List<String> parseAliases(String value) {
        if (value.isBlank() || value.equalsIgnoreCase("none")) {
            return List.of();
        }
        return Arrays.stream(value.split("[,\\s]+")).filter(s -> !s.isBlank()).toList();
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return manager.all().stream().map(CustomCommand::getName).toList();
        }
        if (args.length == 2) {
            return FIELDS;
        }
        if (args.length == 3) {
            return switch (args[1].toLowerCase()) {
                case "enabled" -> List.of("true", "false");
                case "execute-as" -> List.of("PLAYER", "CONSOLE");
                case "permission-mode" -> List.of("EVERYONE", "OP", "PERMISSION");
                default -> List.of();
            };
        }
        return List.of();
    }

    /** Wyjątek sygnalizujący nieznane pole – pozwala na osobny komunikat. */
    private static final class UnknownFieldException extends RuntimeException {
    }
}
