package pl.szczerbal.simplecommands.execution;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pl.szczerbal.simplecommands.config.Messages;
import pl.szczerbal.simplecommands.model.CustomCommand;
import pl.szczerbal.simplecommands.model.ExecuteAs;
import pl.szczerbal.simplecommands.placeholder.PlaceholderContext;
import pl.szczerbal.simplecommands.placeholder.PlaceholderService;
import pl.szczerbal.simplecommands.permission.PermissionService;
import pl.szczerbal.simplecommands.util.TextUtil;

import java.util.List;

/**
 * Wykonuje listę komend zdefiniowaną w {@link CustomCommand}.
 *
 * <p>To centralny punkt logiki "co się dzieje, gdy ktoś wpisze /spawn": kolejno
 * sprawdza włączenie, okno czasowe, uprawnienia, typ nadawcy i cooldown, a następnie
 * podstawia placeholdery i wykonuje komendy jako gracz lub konsola. Cała walidacja
 * jest tu w jednym miejscu, więc DynamicCommand pozostaje bardzo prosty.
 */
public final class CommandExecutorService {

    /** Uprawnienie pozwalające pomijać cooldowny. */
    private static final String COOLDOWN_BYPASS = "simplecommands.cooldown.bypass";

    private final PermissionService permissionService;
    private final CooldownManager cooldownManager;
    private final PlaceholderService placeholderService;
    private final Messages messages;

    public CommandExecutorService(PermissionService permissionService,
                                  CooldownManager cooldownManager,
                                  PlaceholderService placeholderService,
                                  Messages messages) {
        this.permissionService = permissionService;
        this.cooldownManager = cooldownManager;
        this.placeholderService = placeholderService;
        this.messages = messages;
    }

    public void execute(CommandSender sender, CustomCommand command) {
        // 1. Komenda wyłączona
        if (!command.isEnabled()) {
            messages.send(sender, "command-disabled");
            return;
        }

        // 2. Okno czasowej dostępności
        long now = System.currentTimeMillis();
        if (command.getAvailableFrom() > 0 && now < command.getAvailableFrom()) {
            messages.send(sender, "command-not-available-yet");
            return;
        }
        if (command.getAvailableUntil() > 0 && now > command.getAvailableUntil()) {
            messages.send(sender, "command-expired");
            return;
        }

        // 3. Uprawnienia
        if (!permissionService.canUse(sender, command)) {
            messages.send(sender, "no-permission");
            return;
        }

        // 4. Typ nadawcy – komendy "jako gracz" wymagają gracza
        boolean isPlayer = sender instanceof Player;
        if (command.getExecuteAs() == ExecuteAs.PLAYER && !isPlayer) {
            messages.send(sender, "player-only");
            return;
        }

        // 5. Cooldown (tylko gracze, z możliwością pominięcia)
        if (isPlayer && command.getCooldownSeconds() > 0 && !sender.hasPermission(COOLDOWN_BYPASS)) {
            Player player = (Player) sender;
            long remaining = cooldownManager.getRemainingSeconds(command.getName(), player.getUniqueId());
            if (remaining > 0) {
                messages.send(sender, "cooldown", "seconds", String.valueOf(remaining));
                return;
            }
        }

        // 6. Podstawienie placeholderów
        PlaceholderContext ctx = new PlaceholderContext(sender);
        List<String> toRun = placeholderService.applyAll(command.getCommands(), ctx);

        // 7. Wykonanie komend po kolei jako gracz lub konsola
        dispatch(sender, command.getExecuteAs(), toRun);

        // 8. Ustawienie cooldownu po udanym wykonaniu
        if (isPlayer && command.getCooldownSeconds() > 0 && !sender.hasPermission(COOLDOWN_BYPASS)) {
            cooldownManager.apply(command.getName(), ((Player) sender).getUniqueId(), command.getCooldownSeconds());
        }

        // 9. Wiadomość po wykonaniu
        if (command.getMessage() != null && !command.getMessage().isBlank()) {
            sender.sendMessage(TextUtil.color(placeholderService.apply(command.getMessage(), ctx)));
        }
    }

    private void dispatch(CommandSender sender, ExecuteAs executeAs, List<String> commands) {
        CommandSender executor = (executeAs == ExecuteAs.CONSOLE)
                ? Bukkit.getConsoleSender()
                : sender;

        for (String cmd : commands) {
            if (cmd == null || cmd.isBlank()) {
                continue;
            }
            // Wiodący ukośnik nie jest potrzebny dla dispatchCommand – usuwamy go.
            String clean = cmd.startsWith("/") ? cmd.substring(1) : cmd;
            Bukkit.dispatchCommand(executor, clean);
        }
    }
}
