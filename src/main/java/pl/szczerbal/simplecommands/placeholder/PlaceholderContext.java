package pl.szczerbal.simplecommands.placeholder;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Context passed to placeholder resolvers.
 *
 * <p>Holds the command sender and - if it is a player - a reference to the {@link Player}.
 * This lets each resolver decide on its own how to behave for the console.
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
     * @return the player, or null if the command was run from the console.
     */
    public Player getPlayer() {
        return player;
    }

    public boolean isPlayer() {
        return player != null;
    }
}
