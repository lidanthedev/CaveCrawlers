package me.lidan.cavecrawlers.stats;

import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired each time the stats action bar is built, before it is sent. Listeners may replace or
 * append to {@link #getActionBar()}, for example to show an item's charge next to the stats.
 */
@Getter
@Setter
public class ActionBarBuildEvent extends PlayerEvent {
    private static final HandlerList handlers = new HandlerList();
    private @NotNull Component actionBar;

    public ActionBarBuildEvent(Player player, @NotNull Component actionBar) {
        super(player, !Bukkit.isPrimaryThread());
        this.actionBar = actionBar;
    }

    /** Appends {@code extra} after the current action bar, separated by a space. */
    public void append(Component extra) {
        actionBar = actionBar.append(Component.space()).append(extra);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
