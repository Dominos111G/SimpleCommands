package pl.szczerbal.simplecommands.command.dynamic;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import pl.szczerbal.simplecommands.execution.CommandExecutorService;
import pl.szczerbal.simplecommands.model.CustomCommand;

import java.util.Collections;
import java.util.List;

/**
 * Komenda Bukkit reprezentująca pojedynczą komendę utworzoną przez administratora.
 *
 * <p>Rozszerza {@link org.bukkit.command.Command}, dzięki czemu możemy ją zarejestrować
 * bezpośrednio w {@code CommandMap} serwera – gracz wpisuje np. {@code /spawn} zamiast
 * {@code /sc spawn}. Sama klasa nie zawiera logiki biznesowej – deleguje wykonanie do
 * {@link CommandExecutorService}, a jedynie trzyma referencję do definicji
 * {@link CustomCommand}.
 *
 * <p>Definicja jest przechowywana w polu mutowalnym, aby po edycji komendy ({@code /sc edit})
 * podmienić ją bez wyrejestrowywania i ponownej rejestracji w mapie komend.
 */
public final class DynamicCommand extends Command {

    private final CommandExecutorService executorService;
    private volatile CustomCommand definition;

    public DynamicCommand(CustomCommand definition, CommandExecutorService executorService) {
        super(definition.getName());
        this.definition = definition;
        this.executorService = executorService;
        applyMetadata(definition);
    }

    private void applyMetadata(CustomCommand def) {
        setDescription(def.getDescription() == null ? "" : def.getDescription());
        setAliases(def.getAliases() == null ? Collections.emptyList() : def.getAliases());
        // Celowo NIE ustawiamy setPermission() – sprawdzanie uprawnień obsługuje
        // PermissionService, bo wspieramy tryby EVERYONE/OP/PERMISSION.
        setPermission(null);
    }

    /**
     * Podmienia definicję (np. po /sc edit) i odświeża metadane komendy.
     */
    public void updateDefinition(CustomCommand newDefinition) {
        this.definition = newDefinition;
        applyMetadata(newDefinition);
    }

    public CustomCommand getDefinition() {
        return definition;
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
        executorService.execute(sender, definition);
        return true;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        // Komendy użytkownika nie mają zdefiniowanych argumentów – brak podpowiedzi.
        return Collections.emptyList();
    }
}
