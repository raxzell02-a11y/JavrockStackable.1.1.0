package id.my.javrocksmp.stackable;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

public final class StackListener implements Listener {

    private final JavrockStackablePlugin plugin;
    private final StackManager stackManager;

    public StackListener(JavrockStackablePlugin plugin, StackManager stackManager) {
        this.plugin = plugin;
        this.stackManager = stackManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> stackManager.mergeInventory(player), 10L);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack stack = event.getItem().getItemStack();
        if (stackManager.isExcluded(stack)) {
            return;
        }
        stackManager.applyMaxStack(player, stack);
        plugin.getServer().getScheduler().runTask(plugin, () -> stackManager.mergeInventory(player));
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();

        if (current != null && !stackManager.isExcluded(current)) {
            stackManager.applyMaxStack(player, current);
        }
        if (cursor != null && !stackManager.isExcluded(cursor)) {
            stackManager.applyMaxStack(player, cursor);
        }
    }
}
