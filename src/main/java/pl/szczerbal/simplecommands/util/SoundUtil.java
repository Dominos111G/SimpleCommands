package pl.szczerbal.simplecommands.util;

import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.logging.Logger;

public final class SoundUtil {

    private SoundUtil() {
    }

    /**
     * Plays a sound for the player. Returns false if the sound name is invalid
     * (logs a warning but never throws).
     */
    public static boolean play(Player player, String soundName, Logger logger) {
        if (soundName == null || soundName.isBlank()) {
            return false;
        }
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase().replace('.', '_'));
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            return true;
        } catch (IllegalArgumentException e) {
            // Could be a namespaced key like "minecraft:entity.enderman.teleport"
            try {
                player.playSound(player.getLocation(), soundName.toLowerCase(), 1.0f, 1.0f);
                return true;
            } catch (Exception ex) {
                logger.warning("Invalid sound name '" + soundName + "' - skipping. "
                        + "Use /sc edit <cmd> sound-before ENTITY_ENDERMAN_TELEPORT (Bukkit enum) "
                        + "or minecraft:entity.enderman.teleport (namespaced).");
                return false;
            }
        }
    }
}
