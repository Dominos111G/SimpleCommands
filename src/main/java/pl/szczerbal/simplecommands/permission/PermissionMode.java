package pl.szczerbal.simplecommands.permission;

/**
 * Tryb sprawdzania uprawnień dla pojedynczej komendy.
 *
 * <p>EVERYONE   – komenda dostępna dla wszystkich, brak sprawdzania uprawnień.
 * <p>OP         – tylko gracze z uprawnieniami operatora ({@code sender.isOp()}).
 * <p>PERMISSION – sprawdzane jest konkretne uprawnienie (node). Działa natywnie
 *                 z LuckPerms i każdym innym pluginem uprawnień, bo opiera się
 *                 na standardowym API Bukkit {@code sender.hasPermission(node)}.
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
