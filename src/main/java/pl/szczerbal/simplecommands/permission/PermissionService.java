package pl.szczerbal.simplecommands.permission;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import pl.szczerbal.simplecommands.model.CustomCommand;

/**
 * Centralne miejsce decydujące, czy dany nadawca może użyć komendy.
 *
 * <p>Obsługuje trzy tryby ({@link PermissionMode}). Tryb PERMISSION opiera się na
 * standardowym {@code sender.hasPermission(node)} – dzięki temu integracja z
 * LuckPerms (oraz dowolnym innym pluginem uprawnień) działa automatycznie, bo
 * LuckPerms wpina się w mechanizm uprawnień Bukkit.
 *
 * <p>Obecność LuckPerms jest wykrywana tylko po to, by zalogować informację i
 * w przyszłości umożliwić rozszerzenia (np. sprawdzanie grup) bez twardej zależności.
 */
public final class PermissionService {

    private final boolean luckPermsPresent;

    public PermissionService() {
        this.luckPermsPresent = Bukkit.getPluginManager().getPlugin("LuckPerms") != null;
    }

    public boolean isLuckPermsPresent() {
        return luckPermsPresent;
    }

    /**
     * @return true jeśli nadawca ma prawo wykonać tę komendę.
     */
    public boolean canUse(CommandSender sender, CustomCommand command) {
        return switch (command.getPermissionMode()) {
            case EVERYONE -> true;
            case OP -> sender.isOp();
            case PERMISSION -> {
                String node = command.getPermission();
                // Brak zdefiniowanego node = traktujemy jak dostępne dla wszystkich.
                yield node == null || node.isBlank() || sender.hasPermission(node);
            }
        };
    }
}
