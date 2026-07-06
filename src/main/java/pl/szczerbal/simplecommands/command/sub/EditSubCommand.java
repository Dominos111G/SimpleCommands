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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@code /sc edit <name> <field> <value...>} - edits a single field of a command.
 *
 * <p>The supported fields cover the whole model: enabled, description, permission,
 * permission-mode, cooldown, execute-as, message, aliases, plus operations on the command
 * list (addcommand/removecommand/setcommand) and the time window (available-from/until).
 * After a change the command is immediately saved and reloaded on the fly.
 */
public final class EditSubCommand implements SubCommand {

    private static final List<String> FIELDS = List.of(
            "enabled", "description", "permission", "permission-mode", "cooldown",
            "execute-as", "message", "aliases", "addcommand", "removecommand",
            "setcommand", "available-from", "available-until",
            "sound-before", "sound-after", "delay", "delay-message", "delay-freeze",
            "addarg", "removearg"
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
        return "Edit a field of an existing command.";
    }

    @Override
    public String usage() {
        return "edit <name> <field> <value...>";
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
                int idx = (int) parseLong(value) - 1; // the user counts from 1
                if (idx < 0 || idx >= list.size()) {
                    throw new IllegalArgumentException("invalid command number");
                }
                list.remove(idx);
                builder.commands(list);
            }
            case "setcommand" -> {
                // setcommand <index> <command...>
                String[] parts = value.split(" ", 2);
                if (parts.length < 2) {
                    throw new IllegalArgumentException("usage: setcommand <number> <command>");
                }
                List<String> list = new ArrayList<>(current.getCommands());
                int idx = Integer.parseInt(parts[0]) - 1;
                if (idx < 0 || idx >= list.size()) {
                    throw new IllegalArgumentException("invalid command number");
                }
                list.set(idx, parts[1]);
                builder.commands(list);
            }
            case "available-from" -> builder.availableFrom(parseTime(value));
            case "available-until" -> builder.availableUntil(parseTime(value));
            case "sound-before" -> builder.soundBefore(clearable(value));
            case "sound-after" -> builder.soundAfter(clearable(value));
            case "delay" -> builder.delaySeconds((int) parseLong(value));
            case "delay-message" -> builder.delayMessage(value);
            case "delay-freeze" -> builder.delayFreeze(Boolean.parseBoolean(value));
            case "addarg" -> {
                // addarg <argname> <cmd1>
                String[] parts = value.split(" ", 2);
                if (parts.length < 2) {
                    throw new IllegalArgumentException("usage: addarg <name> <command>");
                }
                String argName = parts[0].toLowerCase();
                Map<String, List<String>> args = new LinkedHashMap<>(current.getArgs());
                List<String> cmds = new ArrayList<>(args.getOrDefault(argName, List.of()));
                cmds.add(parts[1]);
                args.put(argName, cmds);
                builder.args(args);
            }
            case "removearg" -> {
                String argName = value.trim().toLowerCase();
                Map<String, List<String>> args = new LinkedHashMap<>(current.getArgs());
                if (!args.containsKey(argName)) {
                    throw new IllegalArgumentException("arg '" + argName + "' does not exist");
                }
                args.remove(argName);
                builder.args(args);
            }
            default -> throw new UnknownFieldException();
        }
    }

    private long parseTime(String value) {
        // "none"/"-" clears the time window.
        if (value.equalsIgnoreCase("none") || value.equals("-")) {
            return 0;
        }
        long parsed = TimeUtil.parse(value);
        if (parsed == 0) {
            throw new IllegalArgumentException("date format: yyyy-MM-dd HH:mm or 'none'");
        }
        return parsed;
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("a number was expected");
        }
    }

    private String clearable(String value) {
        return (value.equalsIgnoreCase("none") || value.equals("-")) ? "" : value;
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
                case "enabled", "delay-freeze" -> List.of("true", "false");
                case "execute-as" -> List.of("PLAYER", "CONSOLE");
                case "permission-mode" -> List.of("EVERYONE", "OP", "PERMISSION");
                case "sound-before", "sound-after" -> List.of(
                        "ENTITY_ENDERMAN_TELEPORT", "ENTITY_PLAYER_LEVELUP",
                        "BLOCK_NOTE_BLOCK_PLING", "UI_BUTTON_CLICK", "none");
                default -> List.of();
            };
        }
        return List.of();
    }

    /** Exception signalling an unknown field - allows a separate message. */
    private static final class UnknownFieldException extends RuntimeException {
    }
}
