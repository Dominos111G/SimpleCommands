package pl.szczerbal.simplecommands.model;

import pl.szczerbal.simplecommands.permission.PermissionMode;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Niezmienny (immutable) model pojedynczej komendy utworzonej przez administratora.
 *
 * <p>Klasa reprezentuje wyłącznie DANE – nie zawiera logiki wykonania, rejestracji
 * ani I/O. Dzięki temu jest łatwa do testowania i zgodna z zasadą Single
 * Responsibility. Logika jest w osobnych serwisach
 * ({@code CommandExecutorService}, {@code CommandRegistry}, {@code CommandRepository}).
 *
 * <p>Obiekty tworzy się przez {@link Builder}, co eliminuje konstruktory z kilkunastoma
 * argumentami i pozwala na sensowne wartości domyślne.
 */
public final class CustomCommand {

    private final String name;
    private final boolean enabled;
    private final String description;

    // --- Uprawnienia ---
    private final PermissionMode permissionMode;
    private final String permission;           // używane gdy permissionMode == PERMISSION

    private final List<String> aliases;
    private final long cooldownSeconds;
    private final ExecuteAs executeAs;
    private final List<String> commands;        // lista komend wykonywanych po kolei
    private final String message;               // wiadomość po wykonaniu (może być pusta)

    // --- Okno czasowej dostępności (opcjonalne) ---
    // 0 oznacza "brak ograniczenia". Wartości to epoch millis.
    private final long availableFrom;
    private final long availableUntil;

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

    /**
     * @return true jeśli komenda ma zdefiniowane okno czasowej dostępności.
     */
    public boolean hasTimeWindow() {
        return availableFrom > 0 || availableUntil > 0;
    }

    /**
     * @return true jeśli komenda jest aktualnie dostępna względem okna czasowego.
     *         Brak okna => zawsze dostępna.
     */
    public boolean isWithinTimeWindow(long now) {
        if (availableFrom > 0 && now < availableFrom) {
            return false;
        }
        return availableUntil <= 0 || now <= availableUntil;
    }

    /**
     * @return kopia tej komendy zmodyfikowana przez podany builder (do edycji).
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
                .availableUntil(availableUntil);
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    /**
     * Builder z rozsądnymi wartościami domyślnymi.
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

        public CustomCommand build() {
            return new CustomCommand(this);
        }
    }
}
