package pl.szczerbal.simplecommands.command.sub;

import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

/**
 * Pojedyncza podkomenda administracyjna, np. {@code /sc create}.
 *
 * <p>Każda podkomenda to osobna klasa (Single Responsibility), a dodanie nowej
 * sprowadza się do implementacji tego interfejsu i zarejestrowania jej w głównej
 * komendzie – bez modyfikowania istniejących (Open/Closed).
 */
public interface SubCommand {

    /** @return nazwa podkomendy, np. "create". */
    String name();

    /** @return uprawnienie wymagane do użycia podkomendy. */
    String permission();

    /** @return krótki opis pokazywany w /sc help. */
    String description();

    /** @return składnia, np. "create <nazwa> <komenda...>". */
    String usage();

    /**
     * Wykonuje podkomendę.
     *
     * @param sender nadawca
     * @param args   argumenty BEZ nazwy podkomendy (czyli to, co po /sc create)
     */
    void execute(CommandSender sender, String[] args);

    /**
     * Podpowiedzi tab-completion dla argumentów tej podkomendy.
     */
    default List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
