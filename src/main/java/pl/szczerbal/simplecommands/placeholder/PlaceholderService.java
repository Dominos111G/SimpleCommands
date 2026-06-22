package pl.szczerbal.simplecommands.placeholder;

import java.util.ArrayList;
import java.util.List;

/**
 * Rejestr i silnik podstawiania placeholderów.
 *
 * <p>Trzyma listę zarejestrowanych {@link Placeholder} i podstawia ich wartości
 * w dowolnym tekście. Nowy placeholder dodaje się przez {@link #register(Placeholder)}
 * – nie trzeba modyfikować tej klasy.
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
     * Podstawia wszystkie znane placeholdery w tekście.
     *
     * @param input   tekst z placeholderami, np. "tp {player} {x} {y} {z}"
     * @param context kontekst (nadawca / gracz)
     * @return tekst z podstawionymi wartościami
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
