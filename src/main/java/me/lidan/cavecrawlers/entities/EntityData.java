package me.lidan.cavecrawlers.entities;

import lombok.Getter;
import lombok.ToString;
import me.lidan.cavecrawlers.drops.DropsManager;
import me.lidan.cavecrawlers.drops.EntityDrops;
import me.lidan.cavecrawlers.integration.mythic.MythicMobsHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@ToString
public class EntityData {
    protected final LivingEntity entity;
    @Getter
    protected final Map<UUID, Double> damageMap = new HashMap<>();
    private boolean deathHandled;

    public EntityData(LivingEntity entity) {
        this.entity = entity;
    }

    public void addDamage(UUID uuid, double damage) {
        Double oldDamage = damageMap.getOrDefault(uuid, 0.0);
        damageMap.put(uuid, oldDamage + damage);
    }

    public double getDamage(UUID uuid) {
        return damageMap.getOrDefault(uuid, 0.0);
    }

    protected synchronized boolean claimDeath() {
        if (deathHandled) return false;
        deathHandled = true;
        return true;
    }

    /**
     * Called once when the entity is no longer tracked: death, despawn or chunk unload.
     */
    public void onRemove() {
    }

    public void onDeath(EntityDeathEvent event) {
        if (!claimDeath()) return;
        Player player = entity.getKiller();
        String mobId = MythicMobsHook.getInstance().getMobID(entity);
        EntityDrops drops = DropsManager.getInstance().getEntityDrops(mobId);
        if (drops == null) return;
        if (player == null) return;
        drops.roll(player);
    }
}
