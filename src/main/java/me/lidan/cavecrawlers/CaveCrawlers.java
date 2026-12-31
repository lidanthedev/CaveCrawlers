package me.lidan.cavecrawlers;

import com.cryptomorin.xseries.XSound;
import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;
import dev.dejvokep.boostedyaml.spigot.SpigotSerializer;
import dev.triumphteam.gui.guis.BaseGui;
import fr.robotv2.placeholderannotationlib.api.PlaceholderAnnotationProcessor;
import io.lumine.mythic.bukkit.MythicBukkit;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import me.lidan.cavecrawlers.altar.Altar;
import me.lidan.cavecrawlers.altar.AltarDrop;
import me.lidan.cavecrawlers.altar.AltarLoader;
import me.lidan.cavecrawlers.altar.AltarManager;
import me.lidan.cavecrawlers.api.*;
import me.lidan.cavecrawlers.bosses.BossDrop;
import me.lidan.cavecrawlers.bosses.BossDrops;
import me.lidan.cavecrawlers.bosses.BossLoader;
import me.lidan.cavecrawlers.bosses.BossManager;
import me.lidan.cavecrawlers.commands.*;
import me.lidan.cavecrawlers.damage.DamageManager;
import me.lidan.cavecrawlers.drops.*;
import me.lidan.cavecrawlers.entities.EntityManager;
import me.lidan.cavecrawlers.gui.MenuGui;
import me.lidan.cavecrawlers.index.IndexBaseCategoryMenu;
import me.lidan.cavecrawlers.index.IndexCategory;
import me.lidan.cavecrawlers.integration.CaveCrawlersExpansion;
import me.lidan.cavecrawlers.integration.mythic.MythicMobsHook;
import me.lidan.cavecrawlers.items.*;
import me.lidan.cavecrawlers.items.abilities.*;
import me.lidan.cavecrawlers.levels.LevelConfigManager;
import me.lidan.cavecrawlers.listeners.*;
import me.lidan.cavecrawlers.mining.BlockInfo;
import me.lidan.cavecrawlers.mining.BlockLoader;
import me.lidan.cavecrawlers.mining.MiningManager;
import me.lidan.cavecrawlers.objects.ConfigLoader;
import me.lidan.cavecrawlers.objects.ConfigMessage;
import me.lidan.cavecrawlers.objects.SoundOptions;
import me.lidan.cavecrawlers.objects.TitleOptions;
import me.lidan.cavecrawlers.packets.PacketManager;
import me.lidan.cavecrawlers.perks.Perk;
import me.lidan.cavecrawlers.perks.PerksLoader;
import me.lidan.cavecrawlers.prompt.PromptManager;
import me.lidan.cavecrawlers.shop.ShopLoader;
import me.lidan.cavecrawlers.shop.ShopMenu;
import me.lidan.cavecrawlers.skills.*;
import me.lidan.cavecrawlers.stats.*;
import me.lidan.cavecrawlers.integration.BStats;
import me.lidan.cavecrawlers.storage.PlayerSkillsManager;
import me.lidan.cavecrawlers.storage.YamlMigrationTask;
import me.lidan.cavecrawlers.storage.db.Database;
import me.lidan.cavecrawlers.storage.db.PlayerSessionsTable;
import me.lidan.cavecrawlers.storage.db.SkillsTable;
import me.lidan.cavecrawlers.utils.BasicDefaultVersioning;
import me.lidan.cavecrawlers.utils.Cuboid;
import me.lidan.cavecrawlers.utils.Holograms;
import net.md_5.bungee.api.ChatColor;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import revxrsal.commands.Lamp;
import revxrsal.commands.bukkit.BukkitLamp;
import revxrsal.commands.bukkit.actor.BukkitCommandActor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Getter
public final class CaveCrawlers extends JavaPlugin implements CaveCrawlersAPI {
    public static final int TICKS_TO_SECOND = 20;
    public static final long MAX_RETRY_DELAY = 512;
    public static Economy economy = null;
    public static boolean usePlaceholderAPI = false;
    private final AtomicBoolean databaseRetryScheduled = new AtomicBoolean(false);
    private volatile boolean stopping;
    private final AtomicBoolean legacyYamlMigrationRan = new AtomicBoolean(false);
    private final AtomicBoolean legacyYamlMigrationComplete = new AtomicBoolean(false);
    private final AtomicBoolean delayedDataReady = new AtomicBoolean(false);
    private final AtomicBoolean databaseReadyWorkRan = new AtomicBoolean(false);
    private Lamp.Builder<BukkitCommandActor> commandHandlerBuilder;
    private MythicBukkit mythicBukkit;
    private CaveCrawlersExpansion caveCrawlersExpansion;
    private AbsorptionDisplay absorptionDisplay;

    /**
     * Get the plugin instance
     *
     * @return the plugin instance
     */
    public static CaveCrawlers getInstance() {
        return CaveCrawlers.getPlugin(CaveCrawlers.class);
    }

    /**
     * Register serializer
     */
    private static void registerSerializer() {
        ConfigurationSerialization.registerClass(Stats.class);
        ConfigurationSerialization.registerClass(ItemInfo.class);
        ConfigurationSerialization.registerClass(ShopMenu.class);
        ConfigurationSerialization.registerClass(BlockInfo.class);
        ConfigurationSerialization.registerClass(SimpleDrop.class);
        ConfigurationSerialization.registerClass(EntityDrops.class);
        ConfigurationSerialization.registerClass(Cuboid.class);
        ConfigurationSerialization.registerClass(Skill.class);
        ConfigurationSerialization.registerClass(Skills.class);
        ConfigurationSerialization.registerClass(BossDrop.class);
        ConfigurationSerialization.registerClass(BossDrops.class);
        ConfigurationSerialization.registerClass(Perk.class);
        ConfigurationSerialization.registerClass(ConfigMessage.class);
        ConfigurationSerialization.registerClass(SoundOptions.class);
        ConfigurationSerialization.registerClass(TitleOptions.class);
        ConfigurationSerialization.registerClass(Drop.class);
        ConfigurationSerialization.registerClass(AltarDrop.class);
        ConfigurationSerialization.registerClass(Altar.class);
        ConfigurationSerialization.registerClass(CoinSkillReward.class);
        ConfigurationSerialization.registerClass(ItemSkillReward.class);
        ConfigurationSerialization.registerClass(StatSkillReward.class);
        ConfigurationSerialization.registerClass(SkillInfo.class);
    }

    public static CaveCrawlersAPI getAPI() {
        return CaveCrawlers.getInstance();
    }

    /**
     * Runs when the plugin is enabled
     */
    @Override
    public void onEnable() {
        stopping = false;
        // Plugin startup logic
        long start = System.currentTimeMillis();
        commandHandlerBuilder = BukkitLamp.builder(this);
        if (!setupEconomy()) {
            getLogger().severe(String.format("[%s] - Disabled due to no Vault dependency found!", getDescription().getName()));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (getServer().getPluginManager().getPlugin("MythicMobs") != null) {
            mythicBukkit = MythicBukkit.inst();
        }
        registerSerializer();

        saveDefaultResources();
        registerConfig();

        PlayerSkillsManager playerSkillsManager = PlayerSkillsManager.getInstance();
        playerSkillsManager.setServerId();
        log.info("Server session ID: {}", playerSkillsManager.getServerId());
        initializeDatabaseAsync();

        registerCommandResolvers();
        registerCommandCompletions();
        registerCommands();
        registerEvents();

        EntityManager.getInstance().startSweepTask();
        BStats.start(this);

        loadDelayedData();

        long diff = System.currentTimeMillis() - start;
        getLogger().info("Loaded CaveCrawlers! Took " + diff + "ms");
    }

    private void registerMythicHook() {
        if (mythicBukkit == null) {
            return;
        }
        MythicMobsHook mythicMobsHook = MythicMobsHook.getInstance();
        try {
            mythicMobsHook.load();
            registerEvent(mythicMobsHook);
        } catch (Exception e) {
            log.error("Failed to load MythicMobs hook", e);
        }
    }

    private void loadDelayedData() {
        // Delay loading from data dir to allow other plugins/addons to load first
        new BukkitRunnable() {
            @Override
            public void run() {
                long delayStart = System.currentTimeMillis();
                registerFromDataDir();
                // Restore altars left used by a crash
                AltarManager.getInstance().reset();
                MiningManager.getInstance().loadBrokenBlocks();
                delayedDataReady.set(true);
                runDatabaseReadyWorkIfPossible();
                registerPlaceholders();
                startTasks();
                registerMythicHook();
                // Register after all skill/data setup is complete so no join
                // fires loadPlayerAsync before the skill registry is populated.
                registerEvent(new PlayerLifecycleListener());
                long delayDiff = System.currentTimeMillis() - delayStart;
                getLogger().info("Loaded data! Took " + delayDiff + " ms");
            }
        }.runTask(this);
    }

    @Override
    public void registerFromConfigs(JavaPlugin plugin) {
        registerItems(plugin);
        registerShops(plugin);
        registerBlocks(plugin);
        registerDrops(plugin);
        registerBosses(plugin);
        registerPerks(plugin);
        registerAltars(plugin);
    }

    /**
     * Save default resources
     */
    private void saveDefaultResources() {
        if (getDataFolder().exists()) {
            return;
        }
        log.info("Detected first time setup, saving default resources");
        getDataFolder().mkdir();
        saveResource("example-skills.yml", new File(getDataFolder(), "skills/example-skills.yml"));
        saveResource("example-items.yml", new File(getDataFolder(), "items/example-items.yml"));
        saveResource("messages.yml", false);
        saveResource("menu.yml", false);
        saveResource("example-shop.yml", new File(getDataFolder(), "shops/example-shop.yml"));
        saveResource("example-drops.yml", new File(getDataFolder(), "drops/example-drops.yml"));
        saveResource("example-blocks.yml", new File(getDataFolder(), "blocks/example-blocks.yml"));
    }

    /**
     * Register skills
     */
    private void registerSkills() {
        SkillsManager.getInstance().load();
    }

    /**
     * Register bosses
     */
    private void registerBosses(JavaPlugin plugin) {
        BossLoader.getInstance().load(plugin.getDataFolder());
    }

    /**
     * Register config
     */
    private void registerConfig() {
        try {
            YamlDocument.create(new File(getDataFolder(), "config.yml"), getResource("config.yml"), GeneralSettings.builder().setSerializer(SpigotSerializer.getInstance()).build(), UpdaterSettings.builder().setVersioning(new BasicDefaultVersioning(ConfigLoader.VERSION_KEY)).build(), LoaderSettings.builder().setAutoUpdate(true).build());
        } catch (IOException | NullPointerException e) {
            log.error("Failed to load config.yml", e);
            throw new RuntimeException(e);
        }
        reloadConfig();
        Skill.setDefaultXpToLevelList(getConfig().getDoubleList("skill-need-xp"));
    }

    /**
     * Reloads gameplay configuration without unloading this plugin or its addons.
     * Persistent player, database, and pending-world state is intentionally excluded.
     */
    public void reloadLite(CommandSender sender) {
        Map<String, Object> databaseSettingsBefore = getDatabaseSettings();

        registerConfig();
        ConfigMessage.reload();
        MenuGui.reload();
        if (absorptionDisplay != null) {
            absorptionDisplay.reload();
        }

        clearGameplayRegistries();
        IndexBaseCategoryMenu.clearItemCache();

        registerFromConfigs(this);
        reloadContent(SkillsManager.getInstance());

        if (!databaseSettingsBefore.equals(getDatabaseSettings())) {
            sender.sendMessage(ChatColor.YELLOW + "Database settings changed. A full reload or server restart is required for them to take effect.");
        }
    }

    public void reloadContent(ConfigLoader<?> loader) {
        loader.clear();
        IndexBaseCategoryMenu.clearItemCache();
        loader.load();
    }

    private void clearGameplayRegistries() {
        ItemsLoader.getInstance().clear();
        ShopLoader.getInstance().clear();
        BlockLoader.getInstance().clear();
        DropLoader.getInstance().clear();
        BossLoader.getInstance().clear();
        PerksLoader.getInstance().clear();
        AltarLoader.getInstance().clear();
    }

    private Map<String, Object> getDatabaseSettings() {
        if (getConfig().getConfigurationSection("database") == null) {
            return Map.of();
        }
        return new HashMap<>(getConfig().getConfigurationSection("database").getValues(true));
    }

    /**
     * Register drops
     */
    private void registerDrops(JavaPlugin plugin) {
        DropLoader.getInstance().load(plugin.getDataFolder());
    }

    /**
     * Register blocks
     * Used by the custom mining system
     */
    private void registerBlocks(JavaPlugin plugin) {
        BlockLoader.getInstance().load(plugin.getDataFolder());
    }

    /**
     * Register perks
     */
    private void registerPerks(JavaPlugin plugin) {
        PerksLoader.getInstance().load(plugin.getDataFolder());
    }

    /**
     * Register levels
     */
    private void registerLevels() {
        LevelConfigManager.getInstance().saveDefaultConfig();
    }

    /**
     * Register abilities
     */
    private void registerAbilities() {
        AbilityManager abilityManager = AbilityManager.getInstance();
        abilityManager.registerAbility("ERROR_SCYTHE_ABILITY", new ErrorScytheAbility());
        abilityManager.registerAbility("ERROR_BOOM", new BoomAbility(1000, 5));
        abilityManager.registerAbility("FINAL_BOOM", new FinalBoomAbility());
        abilityManager.registerAbility("BASIC_LASER", new LaserAbility("Laser", "Shoot Laser", 10, 100, Particle.END_ROD, 100, 0.1, 16));
        abilityManager.registerAbility("ZOMBIE_SWORD_HEAL", new InstantHealAbility(70, 4, 5000, 120, 5));
        abilityManager.registerAbility("TARGET_MOB", new TargetAbility("BATTLE", "makes mobs battle", 0, 100));
        abilityManager.registerAbility("HURRICANE_SHOT", new MultiShotAbility(5));
        abilityManager.registerAbility("FURY_SHOT", new MultiShotAbility(3, 1000, 3, 4));
        abilityManager.registerAbility("DOUBLE_SHOT", new MultiShotAbility(2, 1000, 3, 4));
        abilityManager.registerAbility("SHIELD_THROW", new MidasAbility(10000, 2));
        abilityManager.registerAbility("SAND_STORM", new SandStorm(10000, 2));
        abilityManager.registerAbility("MIDAS_STAFF", new MidasAbility(10000, 2));
        abilityManager.registerAbility("SHORT_BOW", new ShortBowAbility());
        abilityManager.registerAbility("MULTI_SHORT_BOW", new ShortMultiShotAbility(3));
        abilityManager.registerAbility("TRANSMISSION", new TransmissionAbility(8));
        abilityManager.registerAbility("GOLDEN_LASER", new GoldenLaserAbility());
        abilityManager.registerAbility("PORTABLE_SHOP", new PortableShopAbility());
        abilityManager.registerAbility("SUPER_PORTABLE_SHOP", new AutoPortableShopAbility());
        abilityManager.registerAbility("AUTO_PORTABLE_SHOP", new AutoPortableShopAbility());
        abilityManager.registerAbility("AUTO_FULL_SHOP", new AutoFullShopAbility());
        abilityManager.registerAbility("FREEZE", new FreezeAbility());
        if (mythicBukkit != null) {
            abilityManager.registerAbility("MYTHIC_SKILL", new MythicSkillAbility("SummonSkeletons"));
        }
        abilityManager.registerAbility("HULK", new HulkAbility());
        abilityManager.registerAbility("POTION", new PotionAbility("Potion", "Edit this!", 10, 1000, 1, 1, PotionEffectType.GLOWING, 10, "players"));
        abilityManager.registerAbility("LIGHTNING", new LightningRodAbility());
        abilityManager.registerAbility("SPIRIT_SPECTRE", new SpiritSpectreAbility());
        abilityManager.registerAbility("ETHER_TRANSMISSION", new EtherTransmissionAbility(12));
        abilityManager.registerAbility("FIRE_SPIRAL", new FireSpiralAbility());
        abilityManager.registerAbility("EARTH_SHOOTER", new EarthShooterAbility());
        abilityManager.registerAbility("REAPER_IMPACT", new SoulReaperAbility(1000, 5, 10));
        abilityManager.registerAbility("ARROW_SPIRAL", new ArrowSpiralAbility());
        abilityManager.registerAbility("BUFF", new BuffAbility());
        abilityManager.registerAbility("MULTI_ABILITY", new MultiClickAbility());
        abilityManager.registerAbility("COMMAND", new CommandAbility());
    }

    /**
     * Register items
     */
    public void registerItems(JavaPlugin plugin) {
        ItemsLoader itemsLoader = ItemsLoader.getInstance();
        itemsLoader.load(plugin.getDataFolder());
    }

    /**
     * Register shops
     */
    public void registerShops(JavaPlugin plugin) {
        ShopLoader shopLoader = ShopLoader.getInstance();
        shopLoader.load(plugin.getDataFolder());
    }

    /**
     * Register altars
     */
    public void registerAltars(JavaPlugin plugin) {
        AltarLoader altarLoader = AltarLoader.getInstance();
        altarLoader.load(plugin.getDataFolder());
    }

    /**
     * Register commands
     */
    public void registerCommands() {
        Lamp<BukkitCommandActor> commandHandler = commandHandlerBuilder.build();
        commandHandler.register(new StatCommand());
        commandHandler.register(new CaveCrawlersMainCommand());
        commandHandler.register(new SkillCommand());
        commandHandler.register(new QolCommand());
        commandHandler.register(new MenuCommands());
        commandHandler.register(new SellCommand());
        commandHandler.register(new IndexCommand());
    }

    /**
     * Register command resolvers
     */
    private void registerCommandResolvers() {
        commandHandlerBuilder.parameterTypes(builder -> {
            builder.addParameterType(Altar.class, (mutableStringStream, executionContext) -> {
                return AltarManager.getInstance().getAltar(mutableStringStream.readString());
            }).addParameterType(ChatColor.class, (mutableStringStream, executionContext) -> {
                return ChatColor.valueOf(mutableStringStream.readString());
            }).addParameterType(SkillInfo.class, (mutableStringStream, executionContext) -> {
                return SkillsManager.getInstance().getSkillInfo(mutableStringStream.readString());
            }).addParameterType(StatType.class, (mutableStringStream, executionContext) -> {
                return StatType.valueOf(mutableStringStream.readString());
            }).addParameterType(ItemType.class, (mutableStringStream, executionContext) -> {
                return ItemType.valueOf(mutableStringStream.readString());
            }).addParameterType(IndexCategory.class, (mutableStringStream, executionContext) -> {
                return IndexCategory.valueOf(mutableStringStream.readString());
            }).addParameterType(Sound.class, (mutableStringStream, executionContext) -> {
                return Registry.SOUNDS.get(NamespacedKey.minecraft(mutableStringStream.readString()));
            });
        });
    }

    /**
     * Register command completions
     */
    private void registerCommandCompletions() {
        commandHandlerBuilder.suggestionProviders(builder -> {
            builder
                    .addProvider(OfflinePlayer.class, context -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList())
                    .addProvider(Player.class, context -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList())
                    .addProvider(Sound.class, context -> XSound.getValues().stream()
                            .map(XSound::parseSound)
                            .filter(Objects::nonNull)
                            .map(sound -> Registry.SOUNDS.getKey(sound).getKey())
                            .toList())
                    .addProvider(Material.class, context -> Arrays.stream(Material.values()).map(Enum::name).toList())
                    .addProvider(ItemType.class, context -> Arrays.stream(ItemType.values()).map(ItemType::name).toList())
                    .addProvider(Rarity.class, context -> Arrays.stream(Rarity.values()).map(Enum::name).toList())
                    .addProvider(Altar.class, context -> AltarManager.getInstance().getAltarNames())
                    .addProvider(StatType.class, context -> StatType.names())
                    .addProvider(SkillInfo.class, context -> SkillsManager.getInstance().getSkillInfoMap().keySet());
        });
    }

    private void registerDB() {
        Database db = Database.getInstance();
        db.registerTable(new SkillsTable());
        db.registerTable(new PlayerSessionsTable());
    }

    private void initializeDatabaseAsync() {
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            if (stopping) return;
            if (Database.getInstance().initialize(this)) {
                onDatabaseAvailable();
                return;
            }
            scheduleDatabaseRetry(5);
        });
    }

    private void scheduleDatabaseRetry(long delaySeconds) {
        if (stopping) return;
        if (!databaseRetryScheduled.compareAndSet(false, true)) {
            return;
        }

        getServer().getScheduler().runTaskLaterAsynchronously(this, () -> {
            databaseRetryScheduled.set(false);
            if (stopping) return;
            if (Database.getInstance().initialize(this)) {
                onDatabaseAvailable();
            } else {
                long nextDelay = Math.min(delaySeconds * 2, 5L * MAX_RETRY_DELAY);
                if (delaySeconds >= 5L * MAX_RETRY_DELAY) {
                    log.warn("Database connection failed after max retries. Will continue retrying every {} seconds.", nextDelay);
                }
                scheduleDatabaseRetry(nextDelay);
            }
        }, delaySeconds * TICKS_TO_SECOND);
    }

    private void onDatabaseAvailable() {
        if (stopping) {
            Database.getInstance().shutdown();
            return;
        }
        try {
            registerDB();
            PlayerSkillsManager.getInstance().heartbeat();
            if (!stopping) getServer().getScheduler().runTask(this, this::runDatabaseReadyWorkIfPossible);
        } catch (Exception e) {
            log.warn("Database schema initialization failed; retrying: {}", e.getMessage(), e);
            Database.getInstance().shutdown();
            scheduleDatabaseRetry(5);
        }
    }

    private void runDatabaseReadyWorkIfPossible() {
        if (!Database.getInstance().isAvailable() || !delayedDataReady.get()) {
            return;
        }
        if (!databaseReadyWorkRan.compareAndSet(false, true)) {
            return;
        }
        runLegacyYamlMigrationIfReady();
    }

    private void runLegacyYamlMigrationIfReady() {
        if (!Database.getInstance().isAvailable() || !legacyYamlMigrationRan.compareAndSet(false, true)) {
            return;
        }
        // Skills metadata is now loaded — safe to migrate YAML player files.
        // Runs asynchronously; players are denied at pre-login until completion.
        new YamlMigrationTask(this).runTaskAsynchronously(this);
    }

    /**
     * Register events
     */
    public void registerEvents() {
        registerEvent(new DamageEntityListener());
        registerEvent(new RemoveArrowsListener());
        registerEvent(new ItemChangeListener());
        registerEvent(new UpdateItemsListener());
        registerEvent(new AntiExplodeListener());
        registerEvent(new AntiPlaceListener());
        registerEvent(new MiningListener());
        registerEvent(new EntityDeathListener());
        registerEvent(new SkillXpGainingListener());
        registerEvent(new MenuItemListener());
        registerEvent(new EntityChangeBlockListener());
        registerEvent(new WorldChangeListener());
        registerEvent(new InfoclickListener());
        registerEvent(new RightClickPlayerViewer());
        registerEvent(new AntiStupidStuffListener());
        registerEvent(new PerksListener());
        registerEvent(new FirstJoinListener(this));
        registerEvent(new AltarListener());
        registerEvent(new ChatPromptListener());
        registerEvent(new ChunkUnloadListener());
        registerEvent(new EntityRemoveListener());
        registerEvent(new StartupJoinGateListener());
        PacketManager.getInstance().cancelDamageIndicatorParticle();
        PacketManager.getInstance().preventClientPacketsDuringPlayerDataLoad();
        absorptionDisplay = new AbsorptionDisplay(this);
        registerEvent(absorptionDisplay);
        absorptionDisplay.reload();
    }

    /**
     * Register placeholders
     */
    public void registerPlaceholders() {
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            PlaceholderAnnotationProcessor processor = new PlaceholderAnnotationProcessor.Builder()
                    .separator("_")
                    .debug(false)
                    .build();
            caveCrawlersExpansion = new CaveCrawlersExpansion(processor);
            caveCrawlersExpansion.register();
            usePlaceholderAPI = true;
        }
    }

    /**
     * Start tasks
     */
    public void startTasks() {
        getServer().getScheduler().runTaskTimer(this, bukkitTask -> {
            StatsManager.getInstance().statLoop();
            if (getConfig().getBoolean("night-vision")) {
                Bukkit.getOnlinePlayers().forEach(player -> {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, -1, 1, true, false, false));
                });
            }
            ItemsManager.getInstance().loadNotFullyLoadedItems();
        }, 0, TICKS_TO_SECOND);
        long saveIntervalTicks = Math.max(1L, getConfig().getLong("database.save-interval", 30L)) * TICKS_TO_SECOND;
        getServer().getScheduler().runTaskTimerAsynchronously(this, bukkitTask -> {
            if (getConfig().getBoolean("debug")) log.info("Auto saving player data...");
            PlayerSkillsManager.getInstance().saveAllAsync();
        }, saveIntervalTicks, saveIntervalTicks);

        long heartbeatTicks = PlayerSkillsManager.getInstance().getLeaseConfig().heartbeatInterval().toSeconds() * TICKS_TO_SECOND;
        getServer().getScheduler().runTaskTimerAsynchronously(this,
                task -> PlayerSkillsManager.getInstance().heartbeat(), 0, heartbeatTicks);
        getServer().getScheduler().runTaskTimer(this,
                task -> PlayerSkillsManager.getInstance().checkLeaseHealth(), 1, 1);
    }

    /**
     * Register event
     *
     * @param listener the listener to register
     */
    public void registerEvent(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    public boolean isLoginAllowed() {
        Database database = Database.getInstance();
        return delayedDataReady.get()
                && ((database.isInitialized() && !database.isAvailable())
                || legacyYamlMigrationComplete.get());
    }

    public void markLegacyYamlMigrationComplete() {
        if (stopping) return;
        getServer().getScheduler().runTask(this, () -> {
            if (stopping) return;
            legacyYamlMigrationComplete.set(true);
            PlayerSkillsManager playerSkillsManager = PlayerSkillsManager.getInstance();
            Bukkit.getOnlinePlayers().forEach(player -> playerSkillsManager.loadPlayerSync(player.getUniqueId()));
            StatsManager.getInstance().loadAllPlayers();
            playerSkillsManager.scheduleLoadsForOnlinePlayers();
            playerSkillsManager.scheduleLoadsForPendingPlayers();
            playerSkillsManager.flushPendingSavesAsync();
        });
    }

    /**
     * Runs when the plugin is disabled
     */
    @Override
    public void onDisable() {
        stopping = true;
        if (absorptionDisplay != null) {
            absorptionDisplay.close();
        }
        // Plugin shutdown logic
        getServer().getScheduler().cancelTasks(this);
        MiningManager.getInstance().regenBlocks();
        try {
            PlayerSkillsManager.getInstance().shutdown();
        } finally {
            Database.getInstance().shutdown();
        }
        AltarManager.getInstance().reset();
        killHolograms();
        closeAllGuis();
        EntityManager.getInstance().clear();
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI") && caveCrawlersExpansion != null) {
            caveCrawlersExpansion.unregister();
        }
    }

    /**
     * Close all guis
     */
    private void closeAllGuis() {
        Bukkit.getOnlinePlayers().forEach(player -> {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof BaseGui) {
                player.closeInventory();
            }
        });
    }

    /**
     * Kill all holograms
     */
    public void killHolograms() {
        Bukkit.getWorlds().forEach(world -> {
            world.getEntities().forEach(entity -> {
                if (entity.getScoreboardTags().contains(Holograms.HOLOGRAM_TAG)) {
                    entity.remove();
                }
            });
        });
    }

    /**
     * Setup economy
     *
     * @return true if economy is setup
     */
    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return true;
    }

    /**
     * Save a resource to a file path
     * Used to save resources to subdirectories in the plugin folder
     *
     * @param resource the resource
     * @param path     the path as File object
     */
    public void saveResource(String resource, File path) {
        if (!path.exists()) {
            path.getParentFile().mkdirs();
            try (InputStream in = getResource(resource);
                 FileOutputStream out = new FileOutputStream(path)) {
                if (in == null) {
                    getLogger().warning("Resource not found: " + resource);
                    return;
                }
                byte[] buffer = new byte[1024];
                int length;
                while ((length = in.read(buffer)) > 0) {
                    out.write(buffer, 0, length);
                }
            } catch (IOException e) {
                log.error("Failed to save resource: {}", resource, e);
            }
        }
    }

    @Override
    public AbilityAPI getAbilityAPI() {
        return AbilityManager.getInstance();
    }

    @Override
    public ActionBarAPI getActionBarAPI() {
        return ActionBarManager.getInstance();
    }

    @Override
    public BossAPI getBossAPI() {
        return BossManager.getInstance();
    }

    @Override
    public DamageAPI getDamageAPI() {
        return DamageManager.getInstance();
    }

    @Override
    public DropsAPI getDropsAPI() {
        return DropsManager.getInstance();
    }

    @Override
    public EntityAPI getEntityAPI() {
        return EntityManager.getInstance();
    }

    @Override
    public ItemsAPI getItemsAPI() {
        return ItemsManager.getInstance();
    }

    @Override
    public MiningAPI getMiningAPI() {
        return MiningManager.getInstance();
    }

    @Override
    public PromptAPI getPromptAPI() {
        return PromptManager.getInstance();
    }

    @Override
    public SkillsAPI getSkillsAPI() {
        return SkillsManager.getInstance();
    }

    @Override
    public StatsAPI getStatsAPI() {
        return StatsManager.getInstance();
    }

    private void registerFromDataDir() {
        registerAbilities();
        registerFromConfigs(this);
        registerSkills();
        registerLevels();
    }
}
