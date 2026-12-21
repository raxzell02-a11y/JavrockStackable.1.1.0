package id.my.javrocksmp.stackable;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class StackCommand implements CommandExecutor, TabCompleter {

    private final JavrockStackablePlugin plugin;
    private final StackManager stackManager;

    public StackCommand(JavrockStackablePlugin plugin, StackManager stackManager) {
        this.plugin = plugin;
        this.stackManager = stackManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§bJavrockStackable §7- Gunakan §f/jstack <reload|merge|limit>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                stackManager.reload();
                sender.sendMessage("§aConfig JavrockStackable berhasil di-reload.");
            }
            case "merge" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("§cPerintah ini hanya untuk player.");
                    return true;
                }
                stackManager.mergeInventory(player);
                sender.sendMessage("§aItem stackable di inventory kamu sudah dirapikan.");
            }
            case "limit" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("§cBatas global: §f" + stackManager.getGlobalMax());
                    return true;
                }
                sender.sendMessage("§bBatas stack kamu: §f" + stackManager.getStackLimit(player)
                        + " §7(komponen max: §f" + stackManager.getComponentMax() + "§7)");
            }
            default -> sender.sendMessage("§cSubcommand tidak dikenal.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("reload", "merge", "limit");
        }
        return List.of();
    }
}
