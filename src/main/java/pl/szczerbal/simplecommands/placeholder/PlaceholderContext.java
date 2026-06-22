package pl.szczerbal.simplecommands.placeholder;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Kontekst przekazywany do resolverów placeholderów.
 *
 * <p>Zawiera nadawcę komendy oraz – jeśli to gracz – referencję do {@link Player}.
 * Dzięki temu pojedynczy resolver decyduje sam, jak zachować się dla konsoli.
 */
public final class PlaceholderContext {

    private final CommandSender sender;
    private final Player player;

    public PlaceholderContext(CommandSender sender) {
        this.sender = sender;
        this.player = (sender instanceof Player p) ? p : null;
    }

    public CommandSender getSender() {
        return sender;
    }

    /**
     * @return gracz, lub null jeśli komenda została wywołana z konsoli.
     */
    public Player getPlayer() {
        return player;
    }

    public boolean isPlayer() {
        return player != null;
    }
}
