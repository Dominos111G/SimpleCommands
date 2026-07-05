package pl.szczerbal.simplecommands.placeholder;

/**
 * A single placeholder, e.g. {@code {player}}.
 *
 * <p>An architecture based on this interface lets new placeholders be added without
 * modifying existing code (Open/Closed Principle) - just create a new class and register
 * it in {@link PlaceholderService}.
 */
public interface Placeholder {

    /**
     * @return the key WITHOUT braces, e.g. {@code "player"} for {@code {player}}.
     */
    String key();

    /**
     * @return the value to insert in place of the placeholder. Never null.
     */
    String resolve(PlaceholderContext context);
}
