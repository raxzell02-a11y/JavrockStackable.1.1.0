package id.my.javrocksmp.stackable;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public final class StackManager {

    private static final int HARD_COMPONENT_CAP = 99;

    private final JavrockStackablePlugin plugin;
    private final NamespacedKey virtualAmountKey;

    private int globalMax;
    private int componentMax;
    private int defaultLimit;
    private boolean skipDamageable;
    private final Set<Material> excludedMaterials = new HashSet<>();
    private final List<Map.Entry<String, Integer>> permissionLimits = new ArrayList<>();

    public StackManager(JavrockStackablePlugin plugin) {
        this.plugin = plugin;
        this.virtualAmountKey = new NamespacedKey(plugin, "virtual_amount");
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        this.globalMax = Math.min(1000, Math.max(1, plugin.getConfig().getInt("global-max-stack", 1000)));
        int configuredComponent = plugin.getConfig().getInt("component-max-stack", HARD_COMPONENT_CAP);
        this.componentMax = Math.min(HARD_COMPONENT_CAP, Math.max(1, configuredComponent));
        this.defaultLimit = Math.min(globalMax, Math.max(1, plugin.getConfig().getInt("default-stack-limit", 64)));
        this.skipDamageable = plugin.getConfig().getBoolean("skip-damageable", true);

        excludedMaterials.clear();
        for (String name : plugin.getConfig().getStringList("excluded-materials")) {
            Material mat = Material.matchMaterial(name);
            if (mat != null) {
                excludedMaterials.add(mat);
            }
        }

        permissionLimits.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("permission-limits");
        if (section != null) {
            for (String perm : section.getKeys(false)) {
                int limit = Math.min(globalMax, Math.max(1, section.getInt(perm, defaultLimit)));
                permissionLimits.add(Map.entry(perm, limit));
            }
            permissionLimits.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        }
    }

    public int getGlobalMax() {
        return globalMax;
    }

    public int getComponentMax() {
        return componentMax;
    }

    public int getStackLimit(Player player) {
        if (player == null) {
            return defaultLimit;
        }
        int best = defaultLimit;
        for (Map.Entry<String, Integer> entry : permissionLimits) {
            if (player.hasPermission(entry.getKey())) {
                best = Math.max(best, entry.getValue());
            }
        }
        return Math.min(best, globalMax);
    }

    public boolean isExcluded(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return true;
        }
        Material type = item.getType();
        String name = type.name();

        if (name.endsWith("SHULKER_BOX")) {
            return true;
        }

        if (excludedMaterials.contains(type)) {
            return true;
        }

        if (type.getMaxStackSize() <= 1) {
            return true;
        }

        if (skipDamageable && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof Damageable damageable && damageable.hasDamage()) {
                return true;
            }
        }
        return false;
    }

    public void applyMaxStack(Player player, ItemStack item) {
        if (isExcluded(item)) {
            return;
        }
        int limit = getStackLimit(player);
        int safeComponentLimit = Math.min(componentMax, Math.min(HARD_COMPONENT_CAP, limit));

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        int currentAmount = Math.max(1, item.getAmount());
        int totalVirtual = meta.getPersistentDataContainer().getOrDefault(virtualAmountKey, PersistentDataType.INTEGER, currentAmount);
        int clampedVirtual = Math.min(limit, Math.max(currentAmount, totalVirtual));

        meta.setMaxStackSize(safeComponentLimit);
        meta.getPersistentDataContainer().set(virtualAmountKey, PersistentDataType.INTEGER, clampedVirtual);
        item.setItemMeta(meta);

        if (item.getAmount() > safeComponentLimit) {
            item.setAmount(safeComponentLimit);
        }
    }

    public void mergeInventory(Player player) {
        Inventory inv = player.getInventory();
        int limit = getStackLimit(player);
        int safeComponentLimit = Math.min(componentMax, Math.min(HARD_COMPONENT_CAP, limit));
        ItemStack[] contents = inv.getContents();

        for (int i = 0; i < contents.length; i++) {
            ItemStack base = contents[i];
            if (base == null || base.getType().isAir() || isExcluded(base)) {
                continue;
            }
            applyMaxStack(player, base);

            for (int j = i + 1; j < contents.length; j++) {
                ItemStack other = contents[j];
                if (other == null || other.getType().isAir() || isExcluded(other)) {
                    continue;
                }
                if (!base.isSimilar(other)) {
                    continue;
                }
                int space = safeComponentLimit - base.getAmount();
                if (space <= 0) {
                    break;
                }
                int move = Math.min(space, other.getAmount());
                base.setAmount(base.getAmount() + move);
                int remaining = other.getAmount() - move;
                if (remaining <= 0) {
                    contents[j] = null;
                } else {
                    other.setAmount(remaining);
                    applyMaxStack(player, other);
                }
            }
        }
        inv.setContents(contents);
        player.updateInventory();
    }
}
