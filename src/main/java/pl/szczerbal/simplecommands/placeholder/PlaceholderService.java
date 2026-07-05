package pl.szczerbal.simplecommands.placeholder;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry and engine for placeholder substitution.
 *
 * <p>Holds the list of registered {@link Placeholder}s and substitutes their values in
 * any text. A new placeholder is added via {@link #register(Placeholder)} - this class
 * doesn't need to change.
 */
public final class PlaceholderService {

    private final List<Placeholder> placeholders = new ArrayList<>();

    public void register(Placeholder placeholder) {
        placeholders.add(placeholder);
    }

    public void registerAll(List<Placeholder> list) {
        placeholders.addAll(list);
    }

    /**
     * Substitutes every known placeholder in the text.
     *
     * @param input   text containing placeholders, e.g. "tp {player} {x} {y} {z}"
     * @param context context (sender / player)
     * @return text with substituted values
     */
    public String apply(String input, PlaceholderContext context) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String result = input;
        for (Placeholder placeholder : placeholders) {
            String token = "{" + placeholder.key() + "}";
            if (result.contains(token)) {
                result = result.replace(token, placeholder.resolve(context));
            }
        }
        return result;
    }

    public List<String> applyAll(List<String> inputs, PlaceholderContext context) {
        List<String> out = new ArrayList<>(inputs.size());
        for (String input : inputs) {
            out.add(apply(input, context));
        }
        return out;
    }
}
