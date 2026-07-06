package pl.szczerbal.simplecommands.model;

import pl.szczerbal.simplecommands.permission.PermissionMode;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable model of a single command created by an administrator.
 *
 * <p>This class represents DATA only - it contains no execution, registration or I/O
 * logic. That keeps it easy to test and compliant with the Single Responsibility
 * principle. The logic lives in dedicated services
 * ({@code CommandExecutorService}, {@code CommandRegistry}, {@code CommandRepository}).
 *
 * <p>Instances are built through the {@link Builder}, which avoids constructors with a
 * dozen arguments and provides sensible defaults.
 */
public final class CustomCommand {

    private final String name;
    private final boolean enabled;
    private final String description;

    // --- Permissions ---
    private final PermissionMode permissionMode;
    private final String permission;           // used when permissionMode == PERMISSION

    private final List<String> aliases;
    private final long cooldownSeconds;
    private final ExecuteAs executeAs;
    private final List<String> commands;        // commands executed in order
    private final String message;               // message sent after execution (may be empty)

    // --- Optional time availability window ---
    // 0 means "no limit". Values are epoch millis.
    private final long availableFrom;
    private final long availableUntil;

    // --- Sound effects ---
    private final String soundBefore;
    private final String soundAfter;

    // --- Delay before execution ---
    private final int delaySeconds;
    private final String delayMessage;
    private final boolean delayFreeze;

    // --- Named arguments: arg name -> list of commands to run ---
    private final Map<String, List<String>> args;

    private CustomCommand(Builder builder) {
        this.name = builder.name;
        this.enabled = builder.enabled;
        this.description = builder.description;
        this.permissionMode = builder.permissionMode;
        this.permission = builder.permission;
        this.aliases = List.copyOf(builder.aliases);
        this.cooldownSeconds = builder.cooldownSeconds;
        this.executeAs = builder.executeAs;
        this.commands = List.copyOf(builder.commands);
        this.message = builder.message;
        this.availableFrom = builder.availableFrom;
        this.availableUntil = builder.availableUntil;
        this.soundBefore = builder.soundBefore;
        this.soundAfter = builder.soundAfter;
        this.delaySeconds = builder.delaySeconds;
        this.delayMessage = builder.delayMessage;
        this.delayFreeze = builder.delayFreeze;
        Map<String, List<String>> argsCopy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : builder.args.entrySet()) {
            argsCopy.put(e.getKey(), List.copyOf(e.getValue()));
        }
        this.args = Collections.unmodifiableMap(argsCopy);
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getDescription() {
        return description;
    }

    public PermissionMode getPermissionMode() {
        return permissionMode;
    }

    public String getPermission() {
        return permission;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public long getCooldownSeconds() {
        return cooldownSeconds;
    }

    public ExecuteAs getExecuteAs() {
        return executeAs;
    }

    public List<String> getCommands() {
        return commands;
    }

    public String getMessage() {
        return message;
    }

    public long getAvailableFrom() {
        return availableFrom;
    }

    public long getAvailableUntil() {
        return availableUntil;
    }

    public String getSoundBefore() {
        return soundBefore;
    }

    public String getSoundAfter() {
        return soundAfter;
    }

    public int getDelaySeconds() {
        return delaySeconds;
    }

    public String getDelayMessage() {
        return delayMessage;
    }

    public boolean isDelayFreeze() {
        return delayFreeze;
    }

    public Map<String, List<String>> getArgs() {
        return args;
    }

    public boolean hasArgs() {
        return !args.isEmpty();
    }

    /**
     * @return true if the command has a defined time availability window.
     */
    public boolean hasTimeWindow() {
        return availableFrom > 0 || availableUntil > 0;
    }

    /**
     * @return true if the command is currently available relative to its time window.
     *         No window => always available.
     */
    public boolean isWithinTimeWindow(long now) {
        if (availableFrom > 0 && now < availableFrom) {
            return false;
        }
        return availableUntil <= 0 || now <= availableUntil;
    }

    /**
     * @return a builder pre-filled with this command's values (used for editing).
     */
    public Builder toBuilder() {
        return new Builder(name)
                .enabled(enabled)
                .description(description)
                .permissionMode(permissionMode)
                .permission(permission)
                .aliases(aliases)
                .cooldownSeconds(cooldownSeconds)
                .executeAs(executeAs)
                .commands(commands)
                .message(message)
                .availableFrom(availableFrom)
                .availableUntil(availableUntil)
                .soundBefore(soundBefore)
                .soundAfter(soundAfter)
                .delaySeconds(delaySeconds)
                .delayMessage(delayMessage)
                .delayFreeze(delayFreeze)
                .args(args);
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    /**
     * Builder with sensible defaults.
     */
    public static final class Builder {
        private final String name;
        private boolean enabled = true;
        private String description = "";
        private PermissionMode permissionMode = PermissionMode.PERMISSION;
        private String permission = "";
        private List<String> aliases = Collections.emptyList();
        private long cooldownSeconds = 0;
        private ExecuteAs executeAs = ExecuteAs.PLAYER;
        private List<String> commands = Collections.emptyList();
        private String message = "";
        private long availableFrom = 0;
        private long availableUntil = 0;
        private String soundBefore = "";
        private String soundAfter = "";
        private int delaySeconds = 0;
        private String delayMessage = "&eWait {time}s...";
        private boolean delayFreeze = false;
        private Map<String, List<String>> args = Collections.emptyMap();

        private Builder(String name) {
            this.name = Objects.requireNonNull(name, "name").toLowerCase();
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder description(String description) {
            this.description = description == null ? "" : description;
            return this;
        }

        public Builder permissionMode(PermissionMode permissionMode) {
            this.permissionMode = permissionMode == null ? PermissionMode.PERMISSION : permissionMode;
            return this;
        }

        public Builder permission(String permission) {
            this.permission = permission == null ? "" : permission;
            return this;
        }

        public Builder aliases(List<String> aliases) {
            this.aliases = aliases == null ? Collections.emptyList() : List.copyOf(aliases);
            return this;
        }

        public Builder cooldownSeconds(long cooldownSeconds) {
            this.cooldownSeconds = Math.max(0, cooldownSeconds);
            return this;
        }

        public Builder executeAs(ExecuteAs executeAs) {
            this.executeAs = executeAs == null ? ExecuteAs.PLAYER : executeAs;
            return this;
        }

        public Builder commands(List<String> commands) {
            this.commands = commands == null ? Collections.emptyList() : List.copyOf(commands);
            return this;
        }

        public Builder message(String message) {
            this.message = message == null ? "" : message;
            return this;
        }

        public Builder availableFrom(long availableFrom) {
            this.availableFrom = Math.max(0, availableFrom);
            return this;
        }

        public Builder availableUntil(long availableUntil) {
            this.availableUntil = Math.max(0, availableUntil);
            return this;
        }

        public Builder soundBefore(String soundBefore) {
            this.soundBefore = soundBefore == null ? "" : soundBefore;
            return this;
        }

        public Builder soundAfter(String soundAfter) {
            this.soundAfter = soundAfter == null ? "" : soundAfter;
            return this;
        }

        public Builder delaySeconds(int delaySeconds) {
            this.delaySeconds = Math.max(0, delaySeconds);
            return this;
        }

        public Builder delayMessage(String delayMessage) {
            this.delayMessage = delayMessage == null ? "" : delayMessage;
            return this;
        }

        public Builder delayFreeze(boolean delayFreeze) {
            this.delayFreeze = delayFreeze;
            return this;
        }

        public Builder args(Map<String, List<String>> args) {
            if (args == null || args.isEmpty()) {
                this.args = Collections.emptyMap();
            } else {
                this.args = new LinkedHashMap<>(args);
            }
            return this;
        }

        public CustomCommand build() {
            return new CustomCommand(this);
        }
    }
}
