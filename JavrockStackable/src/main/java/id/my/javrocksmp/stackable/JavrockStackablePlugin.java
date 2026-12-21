package id.my.javrocksmp.stackable;

import org.bukkit.plugin.java.JavaPlugin;

public final class JavrockStackablePlugin extends JavaPlugin {

    private StackManager stackManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.stackManager = new StackManager(this);

        getServer().getPluginManager().registerEvents(new StackListener(this, stackManager), this);

        if (getCommand("jstack") != null) {
            StackCommand cmd = new StackCommand(this, stackManager);
            getCommand("jstack").setExecutor(cmd);
            getCommand("jstack").setTabCompleter(cmd);
        }

        getLogger().info("JavrockStackable aktif! Max global: " + stackManager.getGlobalMax()
                + " | Component cap: " + stackManager.getComponentMax());
    }

    public StackManager getStackManager() {
        return stackManager;
    }
}
