package pl.szczerbal.simplecommands.execution;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import pl.szczerbal.simplecommands.util.TextUtil;

import java.util.UUID;

/**
 * Countdown before command execution. Shows remaining time on the action bar
 * and optionally freezes the player (cancels movement).
 */
public final class DelayTask extends BukkitRunnable implements Listener {

    private final Plugin plugin;
    private final Player player;
    private final UUID playerId;
    private final int totalSeconds;
    private final String messageTemplate;
    private final boolean freeze;
    private final Runnable onComplete;
    private final Runnable onCancel;

    private int remaining;
    private boolean cancelled;

    public DelayTask(Plugin plugin, Player player, int seconds,
                     String messageTemplate, boolean freeze,
                     Runnable onComplete, Runnable onCancel) {
        this.plugin = plugin;
        this.player = player;
        this.playerId = player.getUniqueId();
        this.totalSeconds = seconds;
        this.remaining = seconds;
        this.messageTemplate = messageTemplate;
        this.freeze = freeze;
        this.onComplete = onComplete;
        this.onCancel = onCancel;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        sendActionBar();
        this.runTaskTimer(plugin, 20L, 20L);
    }

    @Override
    public void run() {
        if (cancelled || !player.isOnline()) {
            cleanup();
            return;
        }

        remaining--;

        if (remaining <= 0) {
            clearActionBar();
            cleanup();
            onComplete.run();
        } else {
            sendActionBar();
        }
    }

    private void sendActionBar() {
        String text = messageTemplate
                .replace("{time}", String.valueOf(remaining))
                .replace("{total}", String.valueOf(totalSeconds));
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                new TextComponent(TextUtil.color(text)));
    }

    private void clearActionBar() {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                new TextComponent(""));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onMove(PlayerMoveEvent event) {
        if (!freeze || cancelled) return;
        if (!event.getPlayer().getUniqueId().equals(playerId)) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        if (from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ()) {
            event.setTo(from);
            sendActionBar();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (event.getPlayer().getUniqueId().equals(playerId)) {
            cancelDelay();
        }
    }

    public void cancelDelay() {
        if (cancelled) return;
        cancelled = true;
        clearActionBar();
        cleanup();
        onCancel.run();
    }

    private void cleanup() {
        try {
            cancel();
        } catch (IllegalStateException ignored) {
        }
        HandlerList.unregisterAll(this);
    }
}
