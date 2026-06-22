package pl.szczerbal.simplecommands.placeholder.impl;

import pl.szczerbal.simplecommands.placeholder.Placeholder;
import pl.szczerbal.simplecommands.placeholder.PlaceholderContext;

import java.util.List;

/**
 * Zestaw wbudowanych placeholderów: {player}, {uuid}, {world}, {x}, {y}, {z}.
 *
 * <p>Każdy placeholder to mała, samodzielna klasa wewnętrzna. Wartości dla konsoli
 * (brak gracza) są bezpieczne – zwracamy pusty string lub "CONSOLE", aby uniknąć
 * NPE i niepoprawnych komend.
 */
public final class StandardPlaceholders {

    private StandardPlaceholders() {
    }

    /**
     * @return wszystkie standardowe placeholdery gotowe do rejestracji.
     */
    public static List<Placeholder> all() {
        return List.of(
                new PlayerPlaceholder(),
                new UuidPlaceholder(),
                new WorldPlaceholder(),
                new CoordinatePlaceholder("x"),
                new CoordinatePlaceholder("y"),
                new CoordinatePlaceholder("z")
        );
    }

    static final class PlayerPlaceholder implements Placeholder {
        @Override
        public String key() {
            return "player";
        }

        @Override
        public String resolve(PlaceholderContext ctx) {
            return ctx.isPlayer() ? ctx.getPlayer().getName() : "CONSOLE";
        }
    }

    static final class UuidPlaceholder implements Placeholder {
        @Override
        public String key() {
            return "uuid";
        }

        @Override
        public String resolve(PlaceholderContext ctx) {
            return ctx.isPlayer() ? ctx.getPlayer().getUniqueId().toString() : "";
        }
    }

    static final class WorldPlaceholder implements Placeholder {
        @Override
        public String key() {
            return "world";
        }

        @Override
        public String resolve(PlaceholderContext ctx) {
            return ctx.isPlayer() ? ctx.getPlayer().getWorld().getName() : "";
        }
    }

    /**
     * Współrzędne x/y/z – jedna klasa obsługuje wszystkie osie (brak duplikacji kodu).
     */
    static final class CoordinatePlaceholder implements Placeholder {
        private final String axis;

        CoordinatePlaceholder(String axis) {
            this.axis = axis;
        }

        @Override
        public String key() {
            return axis;
        }

        @Override
        public String resolve(PlaceholderContext ctx) {
            if (!ctx.isPlayer()) {
                return "0";
            }
            var loc = ctx.getPlayer().getLocation();
            return switch (axis) {
                case "x" -> Integer.toString(loc.getBlockX());
                case "y" -> Integer.toString(loc.getBlockY());
                case "z" -> Integer.toString(loc.getBlockZ());
                default -> "0";
            };
        }
    }
}
