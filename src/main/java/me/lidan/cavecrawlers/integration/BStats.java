package me.lidan.cavecrawlers.integration;

import me.lidan.cavecrawlers.items.ItemsManager;
import me.lidan.cavecrawlers.skills.SkillsManager;
import me.lidan.cavecrawlers.storage.db.Database;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.AdvancedPie;
import org.bstats.charts.SimplePie;
import org.bstats.charts.SingleLineChart;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;

/**
 * Anonymous usage stats on https://bstats.org. Server owners opt out in plugins/bStats/config.yml.
 */
public final class BStats {
    // From https://bstats.org/getting-started after registering the plugin.
    private static final int PLUGIN_ID = 36028;

    private BStats() {
    }

    public static void start(JavaPlugin plugin) {
        Metrics metrics = new Metrics(plugin, PLUGIN_ID);
        metrics.addCustomChart(new SimplePie("storage_type", () -> Database.getInstance().isMysql() ? "mysql" : "h2"));
        metrics.addCustomChart(new SingleLineChart("custom_items", () -> ItemsManager.getInstance().getKeys().size()));
        metrics.addCustomChart(new SingleLineChart("skills", () -> SkillsManager.getInstance().getSkillInfoMap().size()));
        metrics.addCustomChart(new AdvancedPie("addons", () -> addons(plugin.getName())));
    }

    /** Plugins that depend or soft-depend on CaveCrawlers. */
    private static Map<String, Integer> addons(String name) {
        Map<String, Integer> addons = new HashMap<>();
        for (Plugin other : Bukkit.getPluginManager().getPlugins()) {
            if (other.getDescription().getDepend().contains(name) || other.getDescription().getSoftDepend().contains(name)) {
                addons.put(other.getName(), 1);
            }
        }
        return addons;
    }
}
