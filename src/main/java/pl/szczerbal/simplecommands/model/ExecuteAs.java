package pl.szczerbal.simplecommands.model;

/**
 * Określa, kto wykonuje listę komend zdefiniowanych w {@link CustomCommand}.
 *
 * <p>PLAYER  – komendy wykonuje gracz, który wpisał komendę (z jego uprawnieniami).
 * <p>CONSOLE – komendy wykonuje konsola serwera (pełne uprawnienia).
 */
public enum ExecuteAs {
    PLAYER,
    CONSOLE;

    /**
     * Bezpieczne parsowanie wartości z konfiguracji – nieznana/null wartość
     * domyślnie zwraca {@link #PLAYER}, dzięki czemu błąd w YAML nie wywala pluginu.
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
