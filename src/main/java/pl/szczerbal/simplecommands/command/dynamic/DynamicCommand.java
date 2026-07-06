package pl.szczerbal.simplecommands.command.dynamic;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import pl.szczerbal.simplecommands.execution.CommandExecutorService;
import pl.szczerbal.simplecommands.model.CustomCommand;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A Bukkit command representing a single command created by an administrator.
 *
 * <p>It extends {@link org.bukkit.command.Command} so we can register it directly into
 * the server's {@code CommandMap} - the player types e.g. {@code /spawn} instead of
 * {@code /sc spawn}. The class contains no business logic - it delegates execution to
 * {@link CommandExecutorService} and merely holds a reference to the {@link CustomCommand}
 * definition.
 *
 * <p>The definition is stored in a mutable field so that after a command is edited
 * ({@code /sc edit}) it can be swapped without unregistering and re-registering it in the
 * command map.
 */
public final class DynamicCommand extends Command {

    private final CommandExecutorService executorService;
    private volatile CustomCommand definition;

    public DynamicCommand(CustomCommand definition, CommandExecutorService executorService) {
        super(definition.getName());
        this.definition = definition;
        this.executorService = executorService;
        applyMetadata(definition);
    }

    private void applyMetadata(CustomCommand def) {
        setDescription(def.getDescription() == null ? "" : def.getDescription());
        setAliases(def.getAliases() == null ? Collections.emptyList() : def.getAliases());
        // We deliberately do NOT call setPermission() - permission checks are handled by
        // PermissionService, because we support the EVERYONE/OP/PERMISSION modes.
        setPermission(null);
    }

    /**
     * Swaps the definition (e.g. after /sc edit) and refreshes the command's metadata.
     */
    public void updateDefinition(CustomCommand newDefinition) {
        this.definition = newDefinition;
        applyMetadata(newDefinition);
    }

    public CustomCommand getDefinition() {
        return definition;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
        executorService.execute(sender, definition, args);
        return true;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1 && definition.hasArgs()) {
            String prefix = args[0].toLowerCase();
            List<String> suggestions = new ArrayList<>();
            for (String key : definition.getArgs().keySet()) {
                if (key.toLowerCase().startsWith(prefix)) {
                    suggestions.add(key);
                }
            }
            return suggestions;
        }
        return Collections.emptyList();
    }
}
