package me.lidan.cavecrawlers.altar;

import lombok.Data;
import me.lidan.cavecrawlers.CaveCrawlers;
import me.lidan.cavecrawlers.entities.BossEntityData;
import me.lidan.cavecrawlers.entities.EntityManager;
import me.lidan.cavecrawlers.items.ItemInfo;
import me.lidan.cavecrawlers.items.ItemsManager;
import me.lidan.cavecrawlers.objects.ConfigMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.*;

@Data
public class Altar implements ConfigurationSerializable {
    private static ItemsManager itemsManager = ItemsManager.getInstance();
    private static EntityManager entityManager = EntityManager.getInstance();

    private String Id;

    private List<Location> altarLocations = new ArrayList<>();
    private Location spawnLocation;
    private List<AltarDrop> spawns = new ArrayList<>();
    private ItemInfo itemToSpawn;
    private Material altarMaterial;
    private Material alterUsedMaterial;
    private ConfigMessage placeAnnounce;
    private ConfigMessage spawnAnnounce;
    private int pointsPerItem;
    private int altarRechargeTime;

    private Map<UUID, Integer> playerPlacedMap = new HashMap<>();
    private Map<UUID, Integer> playerPointsMap = new HashMap<>();
    private Map<UUID, List<ItemStack>> refundMap = new HashMap<>();
    private LivingEntity spawnedEntity;

    public Altar(List<Location> altarLocations, Location spawnLocation, List<AltarDrop> spawns, ItemInfo itemToSpawn, Material altarMaterial, Material alterUsedMaterial, ConfigMessage placeAnnounce, ConfigMessage spawnAnnounce, int pointsPerItem, int altarRechargeTime) {
        this.altarLocations = altarLocations;
        this.spawnLocation = spawnLocation;
        this.spawns = spawns;
        this.itemToSpawn = itemToSpawn;
        this.altarMaterial = altarMaterial;
        this.alterUsedMaterial = alterUsedMaterial;
        this.placeAnnounce = placeAnnounce;
        this.spawnAnnounce = spawnAnnounce;
        this.pointsPerItem = pointsPerItem;
        this.altarRechargeTime = altarRechargeTime;
    }

    public Altar(){
        this(new ArrayList<>(), null, new ArrayList<>(), null, Material.END_PORTAL_FRAME, Material.BEDROCK, null, null, 100, 200);
    }

    public boolean isAltar(Location location) {
        return altarLocations.contains(location);
    }

    public int getTotalPlaced(){
        return playerPlacedMap.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) return;
        if (clickedBlock.getType() != altarMaterial) return;
        if (!isAltar(clickedBlock.getLocation())) return;
        if (itemsManager.getItemFromItemStackSafe(player.getInventory().getItemInMainHand()) != itemToSpawn) return;
        ItemStack refundItem = null;
        boolean finalPlacement = getTotalPlaced() + 1 == altarLocations.size() && !spawns.isEmpty();
        AltarUseEvent useEvent = new AltarUseEvent(player, this, clickedBlock, itemToSpawn,
                player.getInventory().getItemInMainHand().clone(), pointsPerItem, finalPlacement);
        Bukkit.getPluginManager().callEvent(useEvent);
        if (useEvent.isCancelled()) {
            return;
        }
        int points = useEvent.getPoints();
        if (player.getGameMode() != GameMode.CREATIVE) {
            refundItem = player.getInventory().getItemInMainHand().clone();
            refundItem.setAmount(1);
            itemsManager.removeItems(player, itemToSpawn, 1);
        }
        int afterPlace = playerPlacedMap.getOrDefault(player.getUniqueId(), 0) + 1;
        int totalPlaced = getTotalPlaced() + 1;
        playerPlacedMap.put(player.getUniqueId(), afterPlace);
        playerPointsMap.merge(player.getUniqueId(), points, Integer::sum);
        if (!finalPlacement && refundItem != null) {
            refundMap.computeIfAbsent(player.getUniqueId(), ignored -> new ArrayList<>()).add(refundItem);
        }
        clickedBlock.setType(alterUsedMaterial);
        if (placeAnnounce != null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", player.getDisplayName());
            placeholders.put("item", itemToSpawn.getName());
            placeholders.put("amount", String.valueOf(totalPlaced));
            placeholders.put("player_amount", String.valueOf(afterPlace));
            placeholders.put("max_amount", String.valueOf(altarLocations.size()));
            sendAnnounce(placeAnnounce, placeholders, player.getWorld());
        }
        if (totalPlaced == altarLocations.size() && !spawns.isEmpty() && !roll()) {
            refundStoredItems();
            if (refundItem != null) {
                itemsManager.giveItemStacks(player, refundItem);
            }
            playerPlacedMap.clear();
            playerPointsMap.clear();
            resetAltarBlocks();
        }
    }

    public void sendAnnounce(ConfigMessage message, Map<String, String> placeholders, World world){
        if (message == null) return;
        for (Player player : world.getPlayers()) {
            message.sendMessage(player, placeholders);
        }
    }

    private boolean roll() {
        for (AltarDrop spawn : spawns) {
            if (spawn.rollChance()){
                Entity entity = spawn.giveMob(spawnLocation);
                if (!(entity instanceof LivingEntity livingEntity)) return false;
                spawnedEntity = livingEntity;
                onSpawn(livingEntity);
                return true;
            }
        }
        return false;
    }

    public void onSpawn(LivingEntity livingEntity) {
        // An unloaded boss resets the altar, so it must not come back from disk next to a new one
        livingEntity.setPersistent(false);
        BossEntityData entityData = new BossEntityData(livingEntity) {
            @Override
            public void onRemove() {
                Bukkit.getScheduler().runTaskLater(CaveCrawlers.getInstance(), Altar.this::resetAltar, altarRechargeTime);
            }
        };
        for (Map.Entry<UUID, Integer> uuidIntegerEntry : playerPlacedMap.entrySet()) {
            entityData.addPoints(uuidIntegerEntry.getKey(), playerPointsMap.getOrDefault(uuidIntegerEntry.getKey(), uuidIntegerEntry.getValue() * pointsPerItem));
            entityData.addDamage(uuidIntegerEntry.getKey(), 1);
        }
        entityManager.setEntityData(livingEntity.getUniqueId(), entityData);
        playerPlacedMap.clear();
        playerPointsMap.clear();
        refundMap.clear();
        if (spawnAnnounce != null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("entity", livingEntity.getName());
            sendAnnounce(spawnAnnounce, placeholders, livingEntity.getWorld());
        }
    }

    public void resetAltarBlocks() {
        for (Location location : altarLocations) {
            location.getBlock().setType(altarMaterial);
        }
    }

    public void resetAltar(){
        refundAltar();
        resetAltarBlocks();
    }

    public AltarDrop getDropByMobName(@NonNull String mobName) {
        for (AltarDrop spawn : spawns) {
            String value = spawn.getValue();
            if (value != null && value.equalsIgnoreCase(mobName)) {
                return spawn;
            }
        }
        return null;
    }

    public void refundAltar() {
        refundStoredItems();
        playerPlacedMap.clear();
        playerPointsMap.clear();
    }

    private void refundStoredItems() {
        for (Map.Entry<UUID, List<ItemStack>> entry : refundMap.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) continue;
            itemsManager.giveItemStacks(player, entry.getValue().toArray(ItemStack[]::new));
        }
        refundMap.clear();
    }

    public void disableAltar() {
        for (Location location : altarLocations) {
            location.getBlock().setType(alterUsedMaterial);
        }
    }


    @NotNull
    @Override
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("altarLocations", altarLocations);
        map.put("spawnLocation", spawnLocation);
        map.put("spawns", spawns);
        map.put("itemToSpawn", itemToSpawn.getID());
        map.put("altarMaterial", altarMaterial.toString());
        map.put("alterUsedMaterial", alterUsedMaterial.toString());
        map.put("placeAnnounce", ConfigMessage.getIdOfMessage(placeAnnounce));
        map.put("spawnAnnounce", ConfigMessage.getIdOfMessage(spawnAnnounce));
        map.put("pointsPerItem", pointsPerItem);
        map.put("altarRechargeTime", altarRechargeTime);
        return map;
    }

    public static Altar deserialize(Map<String, Object> map) {
        List<Location> altarLocations = (List<Location>) map.get("altarLocations");
        Location spawnLocation = (Location) map.get("spawnLocation");
        List<AltarDrop> spawns = (List<AltarDrop>) map.get("spawns");
        ItemInfo itemToSpawn = itemsManager.getItemByID(map.get("itemToSpawn").toString());
        Material altarMaterial = Material.valueOf(map.get("altarMaterial").toString());
        Material alterUsedMaterial = Material.valueOf(map.get("alterUsedMaterial").toString());
        ConfigMessage placeAnnounce = ConfigMessage.getMessage((String) map.get("placeAnnounce"));
        ConfigMessage spawnAnnounce = ConfigMessage.getMessage((String) map.get("spawnAnnounce"));
        int pointsPerItem = (int) map.getOrDefault("pointsPerItem", 100);
        int altarRechargeTime = (int) map.getOrDefault("altarRechargeTime", 200);
        return new Altar(altarLocations, spawnLocation, spawns, itemToSpawn, altarMaterial, alterUsedMaterial, placeAnnounce, spawnAnnounce, pointsPerItem, altarRechargeTime);
    }
}
