package pl.szczerbal.simplecommands.execution;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.model.ExecuteAs;
import pl.szczerbal.simplecommands.placeholder.PlaceholderContext;
import pl.szczerbal.simplecommands.placeholder.PlaceholderService;
import pl.szczerbal.simplecommands.permission.PermissionService;
import pl.szczerbal.simplecommands.util.TextUtil;

import pl.szczerbal.simplecommands.util.SoundUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Executes the list of commands defined in a {@link CustomCommand}.
 *
 * <p>This is the central point of the "what happens when someone types /spawn" logic:
 * it checks, in order, enabled state, time window, permissions, sender type and cooldown,
 * then substitutes placeholders and runs the commands as the player or the console.
 * All validation lives here in one place, so DynamicCommand stays very simple.
 */
public final class CommandExecutorService {

    /** Permission that allows skipping cooldowns. */
    private static final String COOLDOWN_BYPASS = "simplecommands.cooldown.bypass";

    /** Plugin messaging channel used by BungeeCord/Velocity for proxy actions. */
    private static final String BUNGEE_CHANNEL = "BungeeCord";

    /** Tracks commands currently running on this thread to detect recursive loops. */
    private final ThreadLocal<Set<String>> executing = ThreadLocal.withInitial(HashSet::new);

    private final Plugin plugin;
    private final PermissionService permissionService;
    private final CooldownManager cooldownManager;
    private final PlaceholderService placeholderService;
    private final Messages messages;

    public CommandExecutorService(Plugin plugin,
                                  PermissionService permissionService,
                                  CooldownManager cooldownManager,
                                  PlaceholderService placeholderService,
                                  Messages messages) {
        this.plugin = plugin;
        this.permissionService = permissionService;
        this.cooldownManager = cooldownManager;
        this.placeholderService = placeholderService;
        this.messages = messages;
    }

    public void execute(CommandSender sender, CustomCommand command, String[] playerArgs) {
        // 1. Command disabled
        if (!command.isEnabled()) {
            messages.send(sender, "command-disabled");
            return;
        }

        // 2. Time availability window
        long now = System.currentTimeMillis();
        if (command.getAvailableFrom() > 0 && now < command.getAvailableFrom()) {
            messages.send(sender, "command-not-available-yet");
            return;
        }
        if (command.getAvailableUntil() > 0 && now > command.getAvailableUntil()) {
            messages.send(sender, "command-expired");
            return;
        }

        // 3. Permissions
        if (!permissionService.canUse(sender, command)) {
            messages.send(sender, "no-permission");
            return;
        }

        // 4. Sender type - "as player" commands require a player
        boolean isPlayer = sender instanceof Player;
        if (command.getExecuteAs() == ExecuteAs.PLAYER && !isPlayer) {
            messages.send(sender, "player-only");
            return;
        }

        // 5. Cooldown (players only, can be bypassed)
        if (isPlayer && command.getCooldownSeconds() > 0 && !sender.hasPermission(COOLDOWN_BYPASS)) {
            Player player = (Player) sender;
            long remaining = cooldownManager.getRemainingSeconds(command.getName(), player.getUniqueId());
            if (remaining > 0) {
                messages.send(sender, "cooldown", "seconds", String.valueOf(remaining));
                return;
            }
        }

        // 6. Recursion guard - a command that (directly or indirectly) calls itself
        //    would otherwise cause infinite recursion and crash the server with a
        //    StackOverflowError. If this command is already running in the current call
        //    stack, abort here instead of looping.
        Set<String> active = executing.get();
        if (!active.add(command.getName())) {
            plugin.getLogger().warning("Recursive execution of command '" + command.getName()
                    + "' detected - aborting to prevent an infinite loop.");
            return;
        }
        try {
            // 7. Sound before execution
            if (isPlayer && !command.getSoundBefore().isBlank()) {
                SoundUtil.play((Player) sender, command.getSoundBefore(), plugin.getLogger());
            }

            // 8. Apply the cooldown immediately (before delay) so spamming is blocked
            if (isPlayer && command.getCooldownSeconds() > 0 && !sender.hasPermission(COOLDOWN_BYPASS)) {
                cooldownManager.apply(command.getName(), ((Player) sender).getUniqueId(), command.getCooldownSeconds());
            }

            // 9. Resolve which commands to run (args or default)
            List<String> rawCommands = resolveCommands(sender, command, playerArgs);
            if (rawCommands == null) {
                return;
            }

            // 10. Delay before execution (players only)
            if (isPlayer && command.getDelaySeconds() > 0) {
                Player player = (Player) sender;
                String cmdName = command.getName();
                active.remove(cmdName);

                PlaceholderContext ctx = new PlaceholderContext(sender);
                List<String> toRun = placeholderService.applyAll(rawCommands, ctx);
                String msgText = command.getMessage();
                String soundAfter = command.getSoundAfter();

                new DelayTask(plugin, player, command.getDelaySeconds(),
                        command.getDelayMessage(), command.isDelayFreeze(),
                        () -> {
                            dispatch(player, command.getExecuteAs(), toRun);
                            if (!soundAfter.isBlank()) {
                                SoundUtil.play(player, soundAfter, plugin.getLogger());
                            }
                            if (msgText != null && !msgText.isBlank()) {
                                player.sendMessage(TextUtil.color(
                                        placeholderService.apply(msgText, new PlaceholderContext(player))));
                            }
                        },
                        () -> {
                            messages.send(player, "delay-cancelled");
                        }
                ).start();
                return;
            }

            // 11. Placeholder substitution
            PlaceholderContext ctx = new PlaceholderContext(sender);
            List<String> toRun = placeholderService.applyAll(rawCommands, ctx);

            // 11. Run the commands in order, as the player or the console
            dispatch(sender, command.getExecuteAs(), toRun);

            // 12. Sound after execution
            if (isPlayer && !command.getSoundAfter().isBlank()) {
                SoundUtil.play((Player) sender, command.getSoundAfter(), plugin.getLogger());
            }

            // 13. Message after execution
            if (command.getMessage() != null && !command.getMessage().isBlank()) {
                sender.sendMessage(TextUtil.color(placeholderService.apply(command.getMessage(), ctx)));
            }
        } finally {
            active.remove(command.getName());
        }
    }

    /**
     * Picks the command list to execute: if the command has named args and the player
     * provided one, use that arg's commands. Otherwise fall back to the default list.
     * Returns null if the player gave an invalid arg (message already sent).
     */
    private List<String> resolveCommands(CommandSender sender, CustomCommand command, String[] playerArgs) {
        if (!command.hasArgs() || playerArgs == null || playerArgs.length == 0) {
            return command.getCommands();
        }

        String argName = playerArgs[0].toLowerCase();
        List<String> argCommands = command.getArgs().get(argName);

        if (argCommands != null) {
            return argCommands;
        }

        String available = String.join(", ", command.getArgs().keySet());
        messages.send(sender, "unknown-arg", "arg", playerArgs[0], "args", available);
        return null;
    }

    private void dispatch(CommandSender sender, ExecuteAs executeAs, List<String> commands) {
        CommandSender executor = (executeAs == ExecuteAs.CONSOLE)
                ? Bukkit.getConsoleSender()
                : sender;

        for (String cmd : commands) {
            if (cmd == null || cmd.isBlank()) {
                continue;
            }
            String trimmed = cmd.trim();

            // Special action: switch server through the proxy (Velocity/BungeeCord).
            // Proxy commands like /server can't be run with dispatchCommand (that only
            // executes on the backend), so we send a "Connect" plugin message instead.
            String proxyTarget = parseProxyConnect(trimmed);
            if (proxyTarget != null) {
                connectToProxyServer(sender, proxyTarget);
                continue;
            }

            // A leading slash isn't needed for dispatchCommand - strip it.
            String clean = trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
            Bukkit.dispatchCommand(executor, clean);
        }
    }

    /**
     * Detects the proxy "connect" action tags and returns the target server name.
     *
     * <p>Supported forms (case-insensitive): {@code [server] <name>} and
     * {@code [connect] <name>}. Returns null if the line is a normal command.
     */
    private String parseProxyConnect(String cmd) {
        String lower = cmd.toLowerCase();
        for (String tag : new String[]{"[server]", "[connect]"}) {
            if (lower.startsWith(tag)) {
                return cmd.substring(tag.length()).trim();
            }
        }
        return null;
    }

    /**
     * Sends the player to another proxy server via the BungeeCord/Velocity "Connect"
     * plugin message. This is the correct way to trigger a proxy-side server switch from
     * the backend - it does not rely on the backend knowing the /server command.
     */
    private void connectToProxyServer(CommandSender sender, String server) {
        if (!(sender instanceof Player player)) {
            plugin.getLogger().warning("Proxy connect action requires a player - skipped (console cannot be moved).");
            return;
        }
        if (server.isBlank()) {
            return;
        }
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Connect");
        out.writeUTF(server);
        player.sendPluginMessage(plugin, BUNGEE_CHANNEL, out.toByteArray());
    }
}
