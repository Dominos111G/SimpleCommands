package pl.szczerbal.simplecommands.placeholder;

/**
 * Pojedynczy placeholder, np. {@code {player}}.
 *
 * <p>Architektura oparta o ten interfejs pozwala dodawać nowe placeholdery bez
 * modyfikowania istniejącego kodu (Open/Closed Principle) – wystarczy nowa klasa
 * zarejestrowana w {@link PlaceholderService}.
 */
public interface Placeholder {

    /**
     * @return klucz BEZ nawiasów klamrowych, np. {@code "player"} dla {@code {player}}.
     */
    String key();

    /**
     * @return wartość, którą należy wstawić w miejsce placeholdera. Nigdy null.
     */
    String resolve(PlaceholderContext context);
}
