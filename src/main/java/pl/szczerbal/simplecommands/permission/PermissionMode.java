package pl.szczerbal.simplecommands.permission;

/**
 * Permission check mode for a single command.
 *
 * <p>EVERYONE   - command available to everyone, no permission check.
 * <p>OP         - only players with operator status ({@code sender.isOp()}).
 * <p>PERMISSION - a specific permission node is checked. Works natively with
 *                 LuckPerms and any other permission plugin, because it relies on
 *                 the standard Bukkit API {@code sender.hasPermission(node)}.
 */
public enum PermissionMode {
    EVERYONE,
    OP,
    PERMISSION;

    public static PermissionMode fromString(String raw) {
        if (raw == null) {
            return PERMISSION;
        }
        try {
            return PermissionMode.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return PERMISSION;
        }
    }
}
