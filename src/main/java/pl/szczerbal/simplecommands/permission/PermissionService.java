package pl.szczerbal.simplecommands.permission;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.model.CustomCommand;

/**
 * Central place that decides whether a given sender may use a command.
 *
 * <p>Supports three modes ({@link PermissionMode}). The PERMISSION mode relies on the
 * standard {@code sender.hasPermission(node)} - this means integration with LuckPerms
 * (and any other permission plugin) works automatically, because LuckPerms hooks into
 * the Bukkit permission system.
 *
 * <p>LuckPerms presence is detected only to log information and to allow future
 * extensions (e.g. group checks) without a hard dependency.
 */
public final class PermissionService {

    private final boolean luckPermsPresent;

    public PermissionService() {
        this.luckPermsPresent = Bukkit.getPluginManager().getPlugin("LuckPerms") != null;
    }

    public boolean isLuckPermsPresent() {
        return luckPermsPresent;
    }

    /**
     * @return true if the sender is allowed to run this command.
     */
    public boolean canUse(CommandSender sender, CustomCommand command) {
        return switch (command.getPermissionMode()) {
            case EVERYONE -> true;
            case OP -> sender.isOp();
            case PERMISSION -> {
                String node = command.getPermission();
                // No defined node = treat as available to everyone.
                yield node == null || node.isBlank() || sender.hasPermission(node);
            }
        };
    }
}
