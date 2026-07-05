package pl.szczerbal.simplecommands.model;

/**
 * Defines who runs the list of commands declared in a {@link CustomCommand}.
 *
 * <p>PLAYER  - the commands run as the player who typed the command (with their permissions).
 * <p>CONSOLE - the commands run as the server console (full permissions).
 */
public enum ExecuteAs {
    PLAYER,
    CONSOLE;

    /**
     * Safe parsing of a config value - an unknown/null value defaults to {@link #PLAYER},
     * so a typo in the YAML won't crash the plugin.
     */
    public static ExecuteAs fromString(String raw) {
        if (raw == null) {
            return PLAYER;
        }
        try {
            return ExecuteAs.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return PLAYER;
        }
    }
}
