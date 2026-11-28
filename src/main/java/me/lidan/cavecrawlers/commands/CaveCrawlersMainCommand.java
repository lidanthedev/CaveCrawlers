package me.lidan.cavecrawlers.commands;

import com.cryptomorin.xseries.XItemStack;
import com.cryptomorin.xseries.XMaterial;
import com.zaxxer.hikari.HikariDataSource;
import dev.triumphteam.gui.components.util.ItemNbt;
import me.lidan.cavecrawlers.CaveCrawlers;
import me.lidan.cavecrawlers.altar.Altar;
import me.lidan.cavecrawlers.altar.AltarDrop;
import me.lidan.cavecrawlers.altar.AltarManager;
import me.lidan.cavecrawlers.bosses.BossDrop;
import me.lidan.cavecrawlers.bosses.BossDrops;
import me.lidan.cavecrawlers.commands.completions.*;
import me.lidan.cavecrawlers.drops.DropLoader;
import me.lidan.cavecrawlers.entities.BossEntityData;
import me.lidan.cavecrawlers.entities.EntityManager;
import me.lidan.cavecrawlers.gui.*;
import me.lidan.cavecrawlers.index.EntityHeads;
import me.lidan.cavecrawlers.integration.mythic.MythicMobsHook;
import me.lidan.cavecrawlers.items.*;
import me.lidan.cavecrawlers.items.abilities.AbilityManager;
import me.lidan.cavecrawlers.items.abilities.BoomAbility;
import me.lidan.cavecrawlers.items.abilities.ItemAbility;
import me.lidan.cavecrawlers.levels.LevelConfigManager;
import me.lidan.cavecrawlers.mining.BlockInfo;
import me.lidan.cavecrawlers.mining.BlockLoader;
import me.lidan.cavecrawlers.mining.MiningManager;
import me.lidan.cavecrawlers.objects.ConfigMessage;
import me.lidan.cavecrawlers.packets.PacketManager;
import me.lidan.cavecrawlers.perks.Perk;
import me.lidan.cavecrawlers.perks.PerksManager;
import me.lidan.cavecrawlers.prompt.PromptManager;
import me.lidan.cavecrawlers.shop.ShopItem;
import me.lidan.cavecrawlers.shop.ShopLoader;
import me.lidan.cavecrawlers.shop.ShopManager;
import me.lidan.cavecrawlers.shop.ShopMenu;
import me.lidan.cavecrawlers.shop.editor.ShopEditor;
import me.lidan.cavecrawlers.stats.StatType;
import me.lidan.cavecrawlers.stats.Stats;
import me.lidan.cavecrawlers.stats.StatsManager;
import me.lidan.cavecrawlers.storage.PlayerData;
import me.lidan.cavecrawlers.storage.PlayerDataManager;
import me.lidan.cavecrawlers.storage.PlayerSkillsManager;
import me.lidan.cavecrawlers.storage.db.Database;
import me.lidan.cavecrawlers.storage.db.DbMigrator;
import me.lidan.cavecrawlers.utils.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.json.simple.parser.ParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import revxrsal.commands.annotation.*;
import revxrsal.commands.annotation.Optional;
import revxrsal.commands.bukkit.annotation.CommandPermission;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.bukkit.Bukkit.getConsoleSender;

@Command({"ct", "cc", "cavecrawlers"})
@CommandPermission("cavecrawlers.admin")
public class CaveCrawlersMainCommand {
    private static final Logger log = LoggerFactory.getLogger(CaveCrawlersMainCommand.class);
    private final ShopManager shopManager = ShopManager.getInstance();
    private final ItemsManager itemsManager = ItemsManager.getInstance();
    private final StatsManager statsManager = StatsManager.getInstance();
    private final MiningManager miningManager = MiningManager.getInstance();
    private final AbilityManager abilityManager = AbilityManager.getInstance();
    private final PerksManager perksManager = PerksManager.getInstance();
    private final EntityManager entityManager = EntityManager.getInstance();
    private final AltarManager altarManager = AltarManager.getInstance();
    private final LevelConfigManager levelconfigManager = LevelConfigManager.getInstance();
    private final CaveCrawlers plugin = CaveCrawlers.getInstance();
    private final CustomConfig config = new CustomConfig("test");

    public CaveCrawlersMainCommand() {

    }

    private Component getHelpMessage(HelpCommandType type, String command, String description) {
        String onlyCommand = command.split("<")[0];
        if (onlyCommand.contains("["))
            onlyCommand = onlyCommand.split("\\[")[0];
        if (type == HelpCommandType.TITLE)
            return MiniMessageUtils.miniMessageString("<color:#D3495B><b><title></b></color>", Map.of("title", command));
        if (type == HelpCommandType.COMMAND) {
            onlyCommand = onlyCommand.toLowerCase();
            return MiniMessageUtils.miniMessageString("<click:suggest_command:'<only_command>'><color:#E9724C><u><all_command></u></color></click> <color:#E0AF79><i>- <description></i></color>\n", Map.of("only_command", onlyCommand, "all_command", command, "description", description));
        }
        if (type == HelpCommandType.LINE)
            return MiniMessageUtils.miniMessageString("<color:#c04253>-------------------------------------</color>");
        return MiniMessageUtils.miniMessageString("<red>ERROR</red>");
    }

    @Command({"ct", "cc", "cavecrawlers"})
    public void mainHelpDefault(CommandSender sender) {
        mainHelp(sender);
    }

    @Subcommand("help")
    @CommandPermission("cavecrawlers.admin.help")
    public void mainHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.TITLE, "CaveCrawlers Help", ""));
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc help", "show this message"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item", "item commands"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc shop", "shop commands"));
    }

    @Subcommand("item")
    @CommandPermission("cavecrawlers.admin.help")
    public void itemHelpDefault(CommandSender sender) {
        itemHelp(sender);
    }

    @Subcommand("help item")
    @CommandPermission("cavecrawlers.admin.help")
    public void itemHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.TITLE, "CaveCrawlers Item Help", ""));
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item give <player> <Item id> [amount]", "give a player an item"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item get <Item ID> [amount]", "give yourself an item"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item browse", "open the item browser"));
        sender.sendMessage(getHelpMessage(HelpCommandType.TITLE, "CaveCrawlers Item Editor Help", ""));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item create <id> <material>", "create an item"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item clone <originId> <id>", "clone an item"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit stat <stat> <number>", "edit an item's stat"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit ability <ability>", "edit an item's ability"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit name <name>", "edit an item's name"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit description <description>", "edit an item's description"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit type <type>", "edit an item's type"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit rarity <rarity>", "edit an item's rarity"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit baseItem <material>", "edit an item's base item"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item edit baseItemToHand <id>", "edit an item's base item to the item in your hand"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc item import <id>", "import the item in your hand (advanced)"));
    }

    @Subcommand("shop")
    @CommandPermission("cavecrawlers.admin.help")
    public void shopHelpDefault(CommandSender sender) {
        shopHelp(sender);
    }

    @Subcommand("help shop")
    @CommandPermission("cavecrawlers.admin.help")
    public void shopHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.TITLE, "CaveCrawlers Shop Help", ""));
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc shop create <name>", "create a shop item"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc shop open <shop-name>", "open the shop"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc shop editor <shop-name>", "open the shop editor"));
    }

    @Subcommand("altar")
    @CommandPermission("cavecrawlers.admin.help")
    public void altarHelpDefault(CommandSender sender) {
        altarHelp(sender);
    }

    @Subcommand("help altar")
    @CommandPermission("cavecrawlers.admin.help")
    public void altarHelp(CommandSender sender) {
        /*
        Altar commands:
        /cc altar create <name> - create an altar
        /cc altar addspawn <altar-name> <mob-name> <chance> - add a mob spawn to an altar
        /cc altar addsummonblock <altar-name> - adds the block you are looking at as a summon block
        /cc altar setspawnlocation <altar-name> - sets the spawn location for the altar
        /cc altar info <altar-name> - get info about an altar
         */
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.TITLE, "CaveCrawlers Altar Help", ""));
        sender.sendMessage("");
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc altar create <name>", "create an altar"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc altar addspawn <altar-name> <mob-name> <chance>", "add a mob spawn to an altar"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc altar addsummonblock <altar-name>", "adds the block you are looking at as a summon block"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc altar setspawnlocation <altar-name>", "sets the spawn location for the altar"));
        sender.sendMessage(getHelpMessage(HelpCommandType.COMMAND, "/cc altar info <altar-name>", "get info about an altar"));
    }

    @Subcommand("reload items")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadItems(CommandSender sender) {
        plugin.reloadContent(ItemsLoader.getInstance());
        sender.sendMessage("reloaded Items!");
    }

    @Subcommand("reload shops")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadShops(CommandSender sender) {
        plugin.reloadContent(ShopLoader.getInstance());
        sender.sendMessage("reloaded Shops!");
    }

    @Subcommand("reload blocks")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadBlocks(CommandSender sender) {
        plugin.reloadContent(BlockLoader.getInstance());
        sender.sendMessage("reloaded Blocks!");
    }

    @Subcommand("reload drops")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadDrops(CommandSender sender) {
        plugin.reloadContent(DropLoader.getInstance());
        sender.sendMessage("reloaded Drops!");
    }

    @Subcommand("reload")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reload(CommandSender sender) {
        reloadLite(sender);
    }

    @Subcommand("reload lite")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadLite(CommandSender sender) {
        plugin.reloadLite(sender);
        sender.sendMessage(ChatColor.GREEN + "CaveCrawlers gameplay configuration reloaded!");
    }

    @Subcommand("reload plugin")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadPlugin(CommandSender sender) {
        if (!requirePlugMan(sender)) {
            return;
        }
        reloadPluginInternal();
        sender.sendMessage(ChatColor.GREEN + "CaveCrawlers reloaded!");
    }

    @Subcommand("reload addons")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadAddons(CommandSender sender) {
        if (!requirePlugMan(sender)) {
            return;
        }
        reloadAddonsInternal(sender);
    }

    private boolean requirePlugMan(CommandSender sender) {
        if (Bukkit.getPluginManager().isPluginEnabled("PlugMan")) {
            return true;
        }
        sender.sendMessage(ChatColor.RED + "PlugMan is required for this command!");
        return false;
    }

    private void reloadPluginInternal() {
        Bukkit.dispatchCommand(getConsoleSender(), "plugman reload CaveCrawlers");
    }

    private void reloadAddonsInternal(CommandSender sender) {
        for (String name : addonReloadOrder()) {
            Bukkit.dispatchCommand(getConsoleSender(), "plugman reload " + name);
            sender.sendMessage(ChatColor.GREEN + name + " reloaded!");
        }
    }

    private List<String> addonReloadOrder() {
        Map<String, List<String>> dependencies = new LinkedHashMap<>();
        for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
            var meta = plugin.getPluginMeta();
            if (meta.getPluginDependencies().contains("CaveCrawlers")
                    || meta.getPluginSoftDependencies().contains("CaveCrawlers")) {
                List<String> required = new ArrayList<>(meta.getPluginDependencies());
                required.addAll(meta.getPluginSoftDependencies());
                dependencies.put(plugin.getName(), required);
            }
        }
        return PluginReloadOrder.ordered(dependencies);
    }

    @Subcommand("reload all")
    @CommandPermission("cavecrawlers.admin.reload")
    public void reloadAll(CommandSender sender) {
        if (!requirePlugMan(sender)) {
            return;
        }
        var title = Title.title(
                MiniMessageUtils.miniMessage("<gold><bold>Game Updating</bold></gold>"), Component.empty(),
                Title.Times.times(Duration.ZERO,
                        Duration.ofSeconds(5), Duration.ofSeconds(1)));
        Bukkit.getOnlinePlayers().forEach(player -> player.showTitle(title));
        // Disable addons first, consumers before providers, so they save while the core database is still open.
        for (String name : addonReloadOrder().reversed()) {
            Bukkit.dispatchCommand(getConsoleSender(), "plugman disable " + name);
        }
        reloadPluginInternal();
        sender.sendMessage(ChatColor.GREEN + "CaveCrawlers reloaded!");
        reloadAddonsInternal(sender);
    }

    @Subcommand("config saveStats")
    @CommandPermission("cavecrawlers.admin.config")
    public void saveStats(Player sender) {
        config.set("stat", statsManager.getStats(sender));
        sender.sendMessage("set stat to your stats!");
        config.save();
    }

    @Subcommand("config saveConfMsg")
    @CommandPermission("cavecrawlers.admin.config")
    public void saveConfigMessage(Player sender) {
        config.set("conf-msg", new ConfigMessage("error %player_name%", "Cool %player_name%", Sound.BLOCK_ANVIL_DESTROY));
        sender.sendMessage("Saved Config Message!");
        config.save();
    }

    @Subcommand("config sendConfMsg")
    @CommandPermission("cavecrawlers.admin.config")
    public void sendConfigMessage(Player sender) {
        ConfigMessage message = (ConfigMessage) config.get("conf-msg");
        message.sendMessage(sender);
    }

    @Subcommand("config send")
    @CommandPermission("cavecrawlers.admin.config")
    public void sendConfig(Player sender, String key) {
        sender.sendMessage("" + config.get(key));
    }

    @Subcommand("config save")
    @CommandPermission("cavecrawlers.admin.config")
    public void saveConfig(CommandSender sender) {
        config.save();
    }

    @Subcommand("config reload")
    @CommandPermission("cavecrawlers.admin.config")
    public void reloadConfig(CommandSender sender) {
        config.load();
    }

    @Subcommand("item getID")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemGetID(Player sender) {
        ItemStack hand = sender.getInventory().getItemInMainHand();
        String ID = itemsManager.getIDofItemStack(hand);
        sender.sendMessage(Objects.requireNonNullElse(ID, "This is not a Custom Item!"));
    }

    @Subcommand("item update")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemUpdate(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemStack updateItemStack = itemsManager.updateItemStack(hand);
        sender.getEquipment().setItem(EquipmentSlot.HAND, updateItemStack);
    }

    @Subcommand("item updateInv")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemUpdateInv(Player sender) {
        itemsManager.updatePlayerInventory(sender);
    }

    @Subcommand("item give")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemGive(CommandSender sender, Player player, @Named("Item id") @SuggestWith(ItemIDCompletions.class) String id, @Default("1") int amount) {
        ItemInfo itemInfo = itemsManager.getItemByID(id);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! ITEM DOESN'T EXIST!");
            return;
        }
        itemsManager.giveItem(player, itemInfo, amount);
    }

    @Subcommand("item get")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemGet(Player sender, @Named("Item ID") @SuggestWith(ItemIDCompletions.class) String id, @Default("1") int amount) {
        itemGive(sender, sender, id, amount);
    }

    @Subcommand("item editBase")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditBase(Player sender, @Optional @Named("Item ID") @SuggestWith(ItemIDCompletions.class) String id) {
        if (id == null) {
            id = itemsManager.getIDofItemStackSafe(sender.getEquipment().getItemInMainHand());
        }
        ItemInfo itemInfo = itemsManager.getItemByID(id);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! ITEM DOESN'T EXIST!");
            return;
        }
        XItemStack.giveOrDrop(sender, itemInfo.getBaseItem());
        sender.sendMessage(MiniMessageUtils.miniMessage("<gold>Editing: base item of <item_id>\n" +
                "<gold>After you finish editing it hold it and click\n" +
                "<hover:show_text:'<yellow>Click to save'><click:run_command:'/ct item edit baseitemtohand <item_id>'><b><yellow>CLICK TO SAVE</b></click></hover>", Map.of("item_id", id)));
    }

    @Subcommand("item import")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemImport(Player sender, @SuggestWith(HandIDCompletions.class) String id) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();

        ItemInfo oldInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (oldInfo != null) {
            sender.sendMessage("ERROR! Item already has id!");
            sender.sendMessage("Don't want that? remove with the id /cc item remove-id");
            return;
        }

        if (id.equals("FILL")) {
            id = HandIDCompletions.getFillID(sender).iterator().next();
            sender.sendMessage("Fill: " + id);
        }

        id = StringUtils.toScreamingSnakeCase(id);
        if (itemsManager.getItemByID(id) != null) {
            sender.sendMessage("ERROR! ITEM ALREADY EXISTS!");
            return;
        }
        ItemInfo itemInfo;
        try {
            ItemImporter exporter = new ItemImporter(hand);
            itemInfo = exporter.toItemInfo();
        } catch (Exception error) {
            sender.sendMessage("Seems like you didn't use the right format but I'll try to create the item anyways");
            String name = id.replace("_", " ");
            name = StringUtils.setTitleCase(name);
            Stats stats = new Stats();
            itemInfo = new ItemInfo(name, stats, ItemType.MATERIAL, hand, Rarity.COMMON);
        }

        itemsManager.setItem(id, itemInfo);
        ItemStack itemStack = itemsManager.buildItem(itemInfo, 1);
        sender.getInventory().addItem(itemStack);

        sender.sendMessage("Imported Item with id " + id);
    }

    @Subcommand("item remove-id")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemRemoveID(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemNbt.removeTag(hand, ItemsManager.ITEM_ID);
        sender.sendMessage("Removed ID from Item! it will no longer update or apply stats!");
    }

    @Subcommand("item remove")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemRemove(CommandSender sender, @Named("Item ID") @SuggestWith(ItemIDCompletions.class) String id, @Default("false") boolean confirm) {
        ItemInfo itemInfo = itemsManager.getItemByID(id);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! ITEM DOESN'T EXIST!");
            return;
        }
        if (sender instanceof Player player && !confirm) {
            new ConfirmGui(player, MiniMessageUtils.miniMessage("<red>Remove <id>?", Map.of("id", id)), () -> {
                itemsManager.removeItem(id);
                player.sendMessage("Removed Item!");
            }).open();
            return;
        }
        itemsManager.removeItem(id);
        sender.sendMessage("Removed Item!");
    }

    @Subcommand("item browse")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemBrowse(Player sender, @Optional String query) {
        if (query == null) {
            query = "";
        }
        new ItemsGui(sender, query).open();
    }

    // item creating and editing commands:
    // item create <id> <material> - create item with id and material
    // you must hold an item with an already existing id to edit
    // item edit stat <stat> <number> - edit held item's stat
    // item edit ability <ability> - edit held item's  ability
    // item edit name <name> - edit held item's name
    // item edit description <description> - edit held item's description
    // item edit type <type> - edit held item's type
    // item edit rarity <rarity> - edit held item's rarity
    // item edit baseItem <material> - edit held item's base item
    @Subcommand("item create")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemCreate(Player sender, String id, Material material) {
        id = StringUtils.toScreamingSnakeCase(id);
        if (itemsManager.getItemByID(id) != null) {
            sender.sendMessage("ERROR! ITEM ALREADY EXISTS!");
            return;
        }
        String name = id.replace("_", " ");
        name = StringUtils.setTitleCase(name);
        Stats stats = new Stats();
        ItemInfo itemInfo = new ItemInfo(name, stats, ItemType.MATERIAL, material, Rarity.COMMON);
        itemsManager.setItem(id, itemInfo);
        ItemStack itemStack = itemsManager.buildItem(itemInfo, 1);
        sender.getInventory().addItem(itemStack);
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Created Item with id <id>", Map.of("id", id)));
    }

    @Subcommand("item clone")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemClone(Player sender, @SuggestWith(ItemIDCompletions.class) String originId, String id) {
        ItemInfo itemInfo = itemsManager.getItemByID(originId);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! ITEM DOESN'T EXIST!");
            return;
        }

        id = StringUtils.toScreamingSnakeCase(id);
        if (itemsManager.getItemByID(id) != null) {
            sender.sendMessage("ERROR! ITEM ALREADY EXISTS!");
            return;
        }
        itemsManager.setItem(id, itemInfo.clone());
        ItemStack itemStack = itemsManager.buildItem(id, 1);
        sender.getInventory().addItem(itemStack);
        sender.sendMessage("Cloned Item!");
    }

    @Subcommand("item edit stat")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditStat(Player sender, StatType stat, double number) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        itemInfo.getStats().set(stat, number);
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Stat!");
    }

    @Subcommand("item edit ability")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditAbility(Player sender, @SuggestWith(AbilityIDCompletions.class) String abilityId) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        ItemAbility itemAbility = abilityManager.getAbilityByID(abilityId);
        if (itemAbility == null) {
            sender.sendMessage(MiniMessageUtils.miniMessage("<red>ERROR! ABILITY NOT FOUND OR SYNTAX ERROR!"));
            return;
        }

        itemInfo.setAbilityID(abilityId);
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Ability!");
    }

    @Subcommand("item edit name")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditName(Player sender, String name) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        itemInfo.setName(name);
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Name!");
    }

    @Subcommand("item edit description")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditDescription(Player sender, @Default("reset") String description) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        description = ChatColor.translateAlternateColorCodes('&', description);
        if (description.equals("reset")) {
            description = null;
        }
        itemInfo.setDescription(description);
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Description!");
    }

    @Subcommand("item edit type")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditType(Player sender, ItemType type) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        itemInfo.setType(type);
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Type!");
    }

    @Subcommand("item edit rarity")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditRarity(Player sender, Rarity rarity) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        itemInfo.setRarity(rarity);
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Rarity!");
    }

    @Subcommand("item edit baseItem")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditBaseItem(Player sender, Material material) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(hand);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND!");
            return;
        }
        itemInfo.setBaseItem(new ItemStack(material));
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        sender.sendMessage("Updated Base Item!");
    }

    @Subcommand("item edit baseItemToHand")
    @CommandPermission("cavecrawlers.admin.item")
    public void itemEditBaseItemToHand(Player sender, @SuggestWith(ItemIDCompletions.class) String id) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemInfo itemInfoHand = itemsManager.getItemFromItemStack(hand);
        if (itemInfoHand != null) {
            sender.sendMessage("ERROR! HELD ITEM ALREADY HAS ID!");
            return;
        }
        ItemInfo itemInfo = itemsManager.getItemByID(id);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! NO ITEM INFO FOUND BY THE PROVIDED ID!");
            return;
        }
        itemInfo.setBaseItem(new ItemStack(hand));
        itemsManager.setItem(itemInfo.getID(), itemInfo);
        itemUpdate(sender);
        itemsManager.updatePlayerInventory(sender);
        sender.sendMessage("Updated Base Item!");
    }

    @Subcommand("lores")
    @CommandPermission("cavecrawlers.admin.item")
    public void showLore(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) {
            sender.sendMessage("ERROR! NO META FOUND!");
            return;
        }

        List<String> lore = meta.getLore();
        String name = meta.getDisplayName();

        Component nameMessage = MiniMessageUtils.miniMessage(
                "<hover:show_text:'Click to rename'><click:suggest_command:'/ie rename <name_click>'><name></click></hover>",
                Map.of("name", name, "name_click", name.replaceAll("§", "&"))
        );
        sender.sendMessage(nameMessage);

        if (!meta.hasLore()) return;

        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i);
            Component lineMessage = MiniMessageUtils.miniMessage(
                    "<hover:show_text:'Click to edit'><click:suggest_command:'/ie lore set <index> <line_click>'><line></click></hover>",
                    Map.of("index", String.valueOf(i + 1), "line", line, "line_click", line.replaceAll("§", "&"))
            );
            sender.sendMessage(lineMessage);
        }
    }

    @Command("lores")
    @CommandPermission("cavecrawlers.admin.item")
    public void loresCommand(Player sender) {
        showLore(sender);
    }

    @Subcommand("packet test")
    @CommandPermission("cavecrawlers.admin.packet")
    public void packetTest(Player player, int stage) {
        PacketManager packetManager = PacketManager.getInstance();
        packetManager.setBlockDestroyStage(player, player.getTargetBlock(null, 10).getLocation(), stage);
    }

    @Subcommand("nbt set")
    @CommandPermission("cavecrawlers.admin.nbt")
    public void nbtSet(Player sender, String key, String value) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemNbt.setString(hand, key, value);
        sender.sendMessage("set NBT!");
    }

    @Subcommand("nbt get")
    @CommandPermission("cavecrawlers.admin.nbt")
    public void nbtGet(Player sender, String key) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        String value = ItemNbt.getString(hand, key);
        sender.sendMessage("value: " + value);
    }

    @Subcommand("nbt send")
    @CommandPermission("cavecrawlers.admin.nbt")
    public void nbtSend(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) {
            sender.sendMessage("ERROR! NO META FOUND!");
            return;
        }
        PersistentDataContainer dataContainer = meta.getPersistentDataContainer();
        for (NamespacedKey key : dataContainer.getKeys()) {
            if (!dataContainer.has(key, PersistentDataType.STRING)) {
                sender.sendMessage(key + ": NOT A STRING TYPE");
                continue;
            }
            String value = dataContainer.get(key, PersistentDataType.STRING);
            sender.sendMessage(key + ": " + value);
        }
    }

    @Subcommand("pixel auction")
    @CommandPermission("cavecrawlers.admin.pixel")
    public void pixelAuction(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) {
            sender.sendMessage("ERROR! NO META FOUND!");
            return;
        }
        if (!meta.hasLore()) return;
        List<String> lore = meta.getLore();
        List<Integer> linesToDelete = new ArrayList<>();
        int auctionLine = -1;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i);
            if (line.contains(ChatColor.DARK_GRAY + "[")) {
                linesToDelete.add(i);
            }
            if (line.contains("This item can be reforged!")) {
                linesToDelete.add(i);
            }
            if (line.contains("-----------")) {
                auctionLine = i;
            }
            if (auctionLine != -1) {
                linesToDelete.add(i);
            }
        }

        for (int i = linesToDelete.size() - 1; i >= 0; i--) {
            lore.remove((int) linesToDelete.get(i));
        }

        lore.forEach(sender::sendMessage);

        meta.setLore(lore);
        hand.setItemMeta(meta);
        sender.sendMessage("Item DEPIXEL AUCTION");
        pixelReformat(sender);
    }

    @Subcommand("pixel reformat")
    @CommandPermission("cavecrawlers.admin.pixel")
    public void pixelReformat(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) {
            sender.sendMessage("ERROR! NO META FOUND!");
            return;
        }
        if (!meta.hasLore()) return;
        List<String> lore = meta.getLore();
        String lastLine = lore.get(lore.size() - 1);
        String[] splitLastLine = lastLine.split(" ");
        lore.add(0, ChatColor.DARK_GRAY + splitLastLine[1]);
        lore.add(1, "");

        lore.set(lore.size() - 1, splitLastLine[0]);

        meta.setLore(lore);
        hand.setItemMeta(meta);
    }

    @Subcommand("coins set")
    @CommandPermission("cavecrawlers.admin.coins")
    public void coinsSet(CommandSender sender, OfflinePlayer player, double amount) {
        VaultUtils.setCoins(player, amount);
    }

    @Subcommand("coins give")
    @CommandPermission("cavecrawlers.admin.coins")
    public void coinsGive(CommandSender sender, OfflinePlayer player, double amount) {
        VaultUtils.giveCoins(player, amount, "admin_grant", "command");
    }

    @Subcommand("coins take")
    @CommandPermission("cavecrawlers.admin.coins")
    public void coinsTake(CommandSender sender, OfflinePlayer player, double amount) {
        VaultUtils.takeCoins(player, amount, "admin_remove", "command");
    }

    @Subcommand("coins get")
    @CommandPermission("cavecrawlers.admin.coins")
    public void coinsGet(CommandSender sender, OfflinePlayer player) {
        double coins = VaultUtils.getCoins(player);
        sender.sendMessage(player.getName() + " has " + coins);
    }

    @Subcommand("shop open")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopOpen(Player sender, @SuggestWith(ShopIDCompletions.class) String ID) {
        ShopMenu shopMenu = shopManager.getShop(ID);
        shopMenu.open(sender);
    }

    @Subcommand("playerviewer")
    @CommandPermission("cavecrawlers.admin.playerviewer")
    public void playerViewerOpen(Player sender, @Optional Player arg) {
        if (arg == null) {
            arg = sender;
        }
        new PlayerViewer(arg).open(sender);
    }

    @Subcommand("shop add")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopAdd(CommandSender sender, @SuggestWith(ShopIDCompletions.class) String shopId, @SuggestWith(ItemIDCompletions.class) String resultId, @SuggestWith(ItemIDCompletions.class) String ingredientId, int amount) {
        shopManager.addItemToShop(shopId, resultId, ingredientId, amount);
        sender.sendMessage("Added item to shop!");
    }

    @Subcommand("shop create")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopCreate(CommandSender sender, String shopId) {
        if (shopManager.getShop(shopId) != null) {
            sender.sendMessage(MiniMessageUtils.miniMessage("<red>ERROR! SHOP ALREADY EXISTS! <gold>you can edit it with /cc shop editor <shop-name>"));
            return;
        }
        if (shopId.contains(" ")) {
            sender.sendMessage(MiniMessageUtils.miniMessage("<red>ERROR! SHOP ID CANNOT CONTAIN SPACES!"));
            return;
        }
        ShopMenu shop = shopManager.createShop(shopId);
        if (sender instanceof Player player) {
            new ShopEditor(player, shop).open();
        }
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Created shop!"));
    }

    @Subcommand("shop update")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopUpdate(CommandSender sender, @SuggestWith(ShopIDCompletions.class) String shopId, int slotId, @SuggestWith(ItemIDCompletions.class) String ingredientId, int amount) {
        shopManager.updateShop(shopId, slotId, ingredientId, amount);
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Updated shop!"));
    }

    @Subcommand({"shop editor", "shop edit"})
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopEditor(Player sender, @SuggestWith(ShopIDCompletions.class) String shopId) {
        ShopMenu shopMenu = shopManager.getShop(shopId);
        if (shopMenu == null) {
            sender.sendMessage(MiniMessageUtils.miniMessage("<red>ERROR! SHOP NOT FOUND!"));
            return;
        }
        new ShopEditor(sender, shopMenu).open();
    }

    @Subcommand("shop updateCoins")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopUpdateCoins(CommandSender sender, @SuggestWith(ShopIDCompletions.class) String shopId, int slotId, double coins) {
        shopManager.updateShopCoins(shopId, slotId, coins);
        sender.sendMessage("Updated shop!");
    }

    @Subcommand("shop remove-item")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopRemoveItem(CommandSender sender, @SuggestWith(ShopIDCompletions.class) String shopId, int slotId) {
        shopManager.removeShopItem(shopId, slotId);
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Removed slot from shop!"));
    }

    @Subcommand("shop remove")
    @CommandPermission("cavecrawlers.admin.shop")
    public void shopRemove(CommandSender sender, @SuggestWith(ShopIDCompletions.class) String shopId) {
        shopManager.removeShop(shopId);
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Removed shop successfully!"));
    }

    @Subcommand("mining test")
    @CommandPermission("cavecrawlers.admin.mining")
    public void miningTest(CommandSender sender, double miningSpeed, int blockStrength) {
        long ticksToBreak = MiningManager.getTicksToBreak(miningSpeed, blockStrength);
        sender.sendMessage("Ticks to break: " + ticksToBreak);
    }

    @Subcommand("mining getMat")
    @CommandPermission("cavecrawlers.admin.mining")
    public void miningGetMat(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        String mat = hand.getType().name();
        Component message = MiniMessageUtils.miniMessageString(
                "<hover:show_text:'Click to copy'><click:suggest_command:'<material>'><material></click></hover>",
                Map.of("material", mat)
        );
        sender.sendMessage(message);
    }

    @Subcommand("mining getTargetMat")
    @CommandPermission("cavecrawlers.admin.mining")
    public void miningGetTargetMat(Player sender) {
        Block targetBlock = sender.getTargetBlock(null, 10);
        String mat = targetBlock.getType().name();
        Component message = MiniMessageUtils.miniMessageString(
                "<hover:show_text:'Click to copy'><click:suggest_command:'<material>'><material></click></hover>",
                Map.of("material", mat)
        );
        sender.sendMessage(message);
    }

    @Subcommand("mining setHardness")
    @CommandPermission("cavecrawlers.admin.mining")
    public void miningSetHardness(Player sender, int strength, int power) {
        Block targetBlock = sender.getTargetBlock(null, 10);
        BlockInfo blockInfo = new BlockInfo(strength, power, new ArrayList<>());
        Material type = targetBlock.getType();
        if (type == Material.AIR) return;
        miningManager.setBlockInfo(type.name(), blockInfo);
        sender.sendMessage(type + " set strength to " + strength + " and power to " + power);
    }

    @Subcommand("sound play")
    @CommandPermission("cavecrawlers.admin.sound")
    public void soundPlay(Player sender, Sound sound, @Default("1") float volume, @Default("1") float pitch) {
        sender.playSound(sender, sound, volume, pitch);
    }

    @Subcommand("data load")
    @CommandPermission("cavecrawlers.admin.data")
    public void dataLoad(Player sender, @Default("me") Player arg) {
        PlayerDataManager dataManager = PlayerDataManager.getInstance();
        PlayerData playerData = dataManager.loadPlayerData(arg.getUniqueId());
        dataManager.savePlayerDataInMap(arg.getUniqueId(), playerData);
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Player data load requested. <gold>Player Name: <name>", Map.of("name", arg.getName())));
    }

    @Subcommand("data save")
    @CommandPermission("cavecrawlers.admin.data")
    public void dataSave(Player sender, @Default("me") Player arg) {
        if (!requirePlayerData(sender, arg)) return;
        PlayerDataManager dataManager = PlayerDataManager.getInstance();
        dataManager.savePlayerData(arg.getUniqueId());
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Player data save queued. <gold>Player Name: <name>", Map.of("name", arg.getName())));
    }

    @Subcommand("data reset")
    @CommandPermission("cavecrawlers.admin.data")
    public void dataReset(Player sender, @Default("me") Player arg) {
        if (!requirePlayerData(sender, arg)) return;
        PlayerDataManager dataManager = PlayerDataManager.getInstance();
        dataManager.resetPlayerData(arg.getUniqueId());
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Player data reset queued. <gold>Player Name: <name>", Map.of("name", arg.getName())));
    }

    private boolean requirePlayerData(CommandSender sender, Player target) {
        if (PlayerSkillsManager.getInstance().canPersistPlayer(target.getUniqueId())) return true;
        sender.sendMessage(MiniMessageUtils.miniMessage("<red>Player data is unavailable. Please reconnect."));
        return false;
    }

    @Subcommand("data migrate h2-to-mysql")
    @CommandPermission("cavecrawlers.admin.data")
    public void dataMigrateH2ToMySQL(CommandSender sender) {
        migrateDb(sender, "h2", "mysql");
    }

    @Subcommand("data migrate mysql-to-h2")
    @CommandPermission("cavecrawlers.admin.data")
    public void dataMigrateMySQLToH2(CommandSender sender) {
        migrateDb(sender, "mysql", "h2");
    }

    private void migrateDb(CommandSender sender, String fromType, String toType) {
        String currentType = plugin.getConfig().getString("database.type", "h2");
        if (!currentType.equalsIgnoreCase(fromType)) {
            sender.sendMessage(MiniMessageUtils.miniMessage(
                    "<red>Current database is <gold><current></gold>, not <gold><expected></gold>. " +
                            "Set <gold>database.type: <expected></gold> in config.yml first.",
                    Map.of("current", currentType, "expected", fromType)));
            return;
        }

        sender.sendMessage(MiniMessageUtils.miniMessage(
                "<yellow>Starting <from> → <to> migration...",
                Map.of("from", fromType.toUpperCase(), "to", toType.toUpperCase())));

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                PlayerSkillsManager.getInstance().withMigrationBarrier(() -> {
                    try (HikariDataSource targetDs = toType.equalsIgnoreCase("mysql")
                            ? Database.openMysqlSource(plugin, 2)
                            : Database.openH2Source(plugin, 2)) {
                        long startTime = System.currentTimeMillis();
                        int count = DbMigrator.migrateSkills(
                                Database.getInstance().getJdbi(),
                                DbMigrator.toJdbi(targetDs));
                        sender.sendMessage(count == 0
                                ? MiniMessageUtils.miniMessage("<yellow>Source database has no skill data to migrate.")
                                : MiniMessageUtils.miniMessage(
                                "<green>Migration complete! in <yellow><time>ms <gold><count></gold> records copied to <to>. " +
                                        "Set <gold>database.type: <to></gold> in config.yml and restart.",
                                Map.of("count", String.valueOf(count), "to", toType, "time", String.valueOf(System.currentTimeMillis() - startTime))));
                    }
                });
            } catch (Exception e) {
                sender.sendMessage(MiniMessageUtils.miniMessage(
                        "<red>Migration failed: <msg>",
                        Map.of("msg", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName())));
                log.error("DB migration ({} → {}) failed", fromType, toType, e);
            }
        });
    }

    @Subcommand("kill target")
    @CommandPermission("cavecrawlers.admin.kill")
    public void killTarget(Player sender, @Default("1") int amount) {
        // kill the entity the sender is looking at
        for (int i = 0; i < amount; i++) {
            Entity entity = BukkitUtils.getTargetEntity(sender, 20);
            if (entity != null) {
                entity.remove();
            }
        }
    }

    @Subcommand("test refAbility")
    @CommandPermission("cavecrawlers.admin.test")
    public void testRefAbility(Player sender) throws NoSuchFieldException, IllegalAccessException {
        BoomAbility boomAbility = new BoomAbility(100, 100);
        Field baseAbilityDamage = boomAbility.getClass().getDeclaredField("cost");
        baseAbilityDamage.setAccessible(true);
        baseAbilityDamage.set(boomAbility, 20.0);
        plugin.getLogger().info("Ability reflected: " + boomAbility);
    }

    @Subcommand("test griffinCrash")
    @CommandPermission("cavecrawlers.admin.test")
    public void testGriffinCrash(Player sender) {
        Location pos1 = new Location(sender.getWorld(), -88, 88, 148);

        Block block = BukkitUtils.getRandomBlockFilter(pos1, pos1, res -> true);

        sender.teleport(block.getLocation().add(0.5, 2, 0.5));

        sender.sendBlockChange(block.getLocation(), Material.GOLD_BLOCK.createBlockData());

        sender.sendMessage("Got: " + block.getLocation() + " With block: " + block.getType());
    }

    @Subcommand("test line")
    @CommandPermission("cavecrawlers.admin.test")
    public void testLine(Player sender) {
        Location pos1 = sender.getEyeLocation();
        Location pos2 = pos1.clone().add(pos1.getDirection().multiply(50));

        BukkitUtils.runCallbackBetweenTwoPoints(pos1, pos2, 0.5, loc -> {
            sender.spawnParticle(Particle.FLAME, loc, 1, 0, 0, 0, 0);
        });
    }

    @Subcommand("test ability")
    @CommandPermission("cavecrawlers.admin.test")
    public void testAbility(Player sender, String data) throws ParseException {
        ItemAbility ability = abilityManager.getAbilityByID(data);
        if (ability == null) {
            sender.sendMessage("Ability not found!");
            return;
        }
        plugin.getLogger().info("Ability: " + ability);
    }

    @Subcommand("test perks")
    @CommandPermission("cavecrawlers.admin.test")
    public void testPerks(Player sender) {
        Map<String, Perk> perks = perksManager.getPerks(sender);
        sender.sendMessage("Perks: " + perks);
    }

    @Subcommand("test bossSpawn")
    @CommandPermission("cavecrawlers.admin.test")
    public void testBossSpawn(Player sender) {
        if (plugin.getMythicBukkit() == null) {
            sender.sendMessage("MythicBukkit not found!");
            return;
        }
        Entity entity = null;
        try {
            entity = MythicMobsHook.getInstance().spawnMythicMob("TestBoss", sender.getLocation());
        } catch (Exception ignored) {
        }
        if (!(entity instanceof LivingEntity livingEntity)) return;
        entityManager.setEntityData(livingEntity.getUniqueId(), new BossEntityData(livingEntity));
    }

    @Subcommand("test bossConfig")
    @CommandPermission("cavecrawlers.admin.test")
    public void testBossConfig(Player sender) {
        List<BossDrop> drops = List.of(new BossDrop("item", 10, "GOLD_INGOT", 100));
        List<Integer> bonusPoints = List.of(1, 2, 3, 4, 5);
        config.set("bossDrops", new BossDrops(drops, "SkeletalKnight2", null, bonusPoints));
        config.save();
    }

    @Subcommand("test mini-messages")
    @CommandPermission("cavecrawlers.admin.test")
    public void testMiniMessages(Player sender, @Default("<green>Testing Message") String message) {
        Component component = MiniMessageUtils.miniMessage(message);
        sender.sendMessage(component);
    }

    @Subcommand("test prompt")
    @CommandPermission("cavecrawlers.admin.test")
    public void testPrompt(Player sender) {
        CompletableFuture<String> future = PromptManager.getInstance().prompt(sender, "Search");
        future.thenAccept(s -> {
            if (s.isEmpty()) {
                sender.sendMessage("You didn't enter anything!");
            } else {
                sender.sendMessage("You entered: " + s);
            }
        });
        // if exception occurs, it will be handled by the exceptionally block
        future.exceptionally(throwable -> {
            sender.sendMessage("An error occurred: " + throwable.getMessage());
            return null;
        });
    }

    @Subcommand("test armorset")
    @CommandPermission("cavecrawlers.admin.test")
    public void testArmorSet(Player sender, @SuggestWith(ItemIDCompletions.class) String originId, @Suggest({"LEATHER", "IRON", "GOLD", "DIAMOND", "NETHERITE", "CHAINMAIL"}) String materialType) {
        ItemInfo itemInfo = itemsManager.getItemByID(originId);
        if (itemInfo == null) {
            sender.sendMessage("ERROR! ITEM DOESN'T EXIST!");
            return;
        }
        XMaterial material = XMaterial.matchXMaterial(materialType + "_HELMET").orElseThrow();
        if (!material.isSupported()) {
            sender.sendMessage("ERROR! MATERIAL TYPE NOT SUPPORTED!");
            return;
        }
        String[] parts = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
        String setId = originId;
        for (String part : parts) {
            setId = setId.replace(part, "");
        }
        ItemStack originBaseItem = itemInfo.getBaseItem();
        for (String part : parts) {
            String id = setId + part;
            ItemInfo clonedInfo = itemInfo.clone();
            XMaterial materialOpt = XMaterial.matchXMaterial(materialType + "_" + part).orElseThrow();
            ItemStack baseItem = new ItemStack(materialOpt.get());
            try {
                baseItem.setItemMeta(originBaseItem.getItemMeta());
            } catch (IllegalArgumentException error) {
                log.warn("Could not set item meta for {}, using default meta.", id);
            }
            clonedInfo.setBaseItem(baseItem);
            String name = StringUtils.setTitleCase(id.replace("_", " "));
            clonedInfo.setName(name);
            itemsManager.setItem(id, clonedInfo);
            ItemStack itemStack = itemsManager.buildItem(id, 1);
            sender.getInventory().addItem(itemStack);
        }
    }

    @Subcommand("test cooldown")
    @CommandPermission("cavecrawlers.admin.test")
    public void testCooldown(Player sender) {
        ItemStack hand = sender.getEquipment().getItemInMainHand();
        if (hand.getType() == Material.AIR) {
            sender.sendMessage("Hold an item in your hand!");
            return;
        }
        PacketManager.getInstance().setCooldown(sender, hand.getType(), 100);
    }

    @Subcommand("test blockdata")
    @CommandPermission("cavecrawlers.admin.test")
    public void testBlockData(Player sender) {
        try {
            BoostedCustomConfig document = new BoostedCustomConfig(
                    new File(plugin.getDataFolder(), "boosted.yml"));
            Block targetBlock = sender.getTargetBlock(null, 10);
            BlockData blockData = targetBlock.getBlockData();
            sender.sendMessage("Block data: " + blockData.getAsString());
            document.set("testBlockData", blockData.getAsString());
            document.save();
            BlockData loadedBlockData = Bukkit.createBlockData(document.getString("testBlockData"));
            sender.sendMessage("Loaded block data: " + loadedBlockData.getAsString());
        } catch (IOException e) {
            log.error("Error handling boosted.yml", e);
        }
    }

    @Subcommand("test createBlockData")
    @CommandPermission("cavecrawlers.admin.test")
    public void testCreateBlockData(Player sender, String blockDataString) {
        try {
            BlockData blockData = Bukkit.createBlockData(blockDataString);
            sender.sendMessage("Created block data: " + blockData.getAsString());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("Error creating block data: " + e.getMessage());
        }
    }

    @Subcommand("test getface")
    @CommandPermission("cavecrawlers.admin.test")
    public void testGetFace(Player sender) {
        Block targetBlock = sender.getTargetBlock(null, 10);
        BlockFace face = targetBlock.getFace(sender.getLocation().getBlock());
        sender.sendMessage("Looking face: " + face);
    }

    @Subcommand("test getSkull")
    @CommandPermission("cavecrawlers.admin.test")
    public void testGetSkull(Player sender, EntityType entityHead) {
        ItemStack skull = EntityHeads.fromEntityType(entityHead);
        sender.getInventory().addItem(skull);
        sender.sendMessage("Added skull to inventory!");
    }

    @Subcommand("sell admin")
    @CommandPermission("cavecrawlers.sell.admin")
    public void sellAdmin(Player sender) {
        SellAdminGui sellAdminGui = new SellAdminGui(sender);
        sellAdminGui.open();
    }

    @Subcommand("sell sync-prices-shop")
    @CommandPermission("cavecrawlers.sell.sync")
    public void sellSyncPricesShop(CommandSender sender, @SuggestWith(ShopIDCompletions.class) String id) {
        ShopMenu shop = shopManager.getShop(id);
        if (shop == null) {
            sender.sendMessage("Shop not found!");
            return;
        }
        sellSyncPricesForShop(shop, sender);

        SellMenu.config.save();
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Shop prices synchronized!"));
    }

    private void sellSyncPricesForShop(ShopMenu shop, CommandSender sender) {
        for (ShopItem shopItem : shop.getShopItemList()) {
            sellSyncPricesForShopItem(shopItem, sender);
        }
    }

    private void sellSyncPricesForShopItem(ShopItem shopItem, CommandSender sender) {
        double price = 0;
        String result = shopItem.getResult().getID();
        for (Map.Entry<ItemInfo, Integer> itemInfoIntegerEntry : shopItem.getIngredientsMap().entrySet()) {
            String id = itemInfoIntegerEntry.getKey().getID();
            double basePrice = getSellPrice(id);
            if (basePrice <= 0) {
                sender.sendMessage(MiniMessageUtils.miniMessage("<red>NOT Set <yellow>%s<red> depends on <gold>%s".formatted(result, id)));
                return;
            }
            price += basePrice * itemInfoIntegerEntry.getValue();
        }
        if (price <= 0) {
            sender.sendMessage(MiniMessageUtils.miniMessage("<red>NOT Set <yellow>%s<red> no price".formatted(result)));
            return;
        }
        setSellPrice(result, price / shopItem.getResultAmount(), sender);
    }

    @Subcommand("sell sync-prices-hard")
    @CommandPermission("cavecrawlers.sell.sync")
    public void sellSyncPrices(CommandSender sender) {
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Syncing Compress item prices"));
        ConfigurationSection prices = SellMenu.config.getConfigurationSection("prices");
        for (String key : prices.getKeys(false)) {
            if (key.startsWith("ENCHANTED_") || key.startsWith("FLAWED") || key.startsWith("FINE")) {
                continue;
            }
            double price = prices.getDouble(key);

            // set enchanted price to base * 64
            setSellPrice("ENCHANTED_" + key, price * 64, sender);
            setSellPrice("COMPRESSED_" + key, price * 64, sender);
            if (key.startsWith("ROUGH")) {
                String baseKey = key.replace("ROUGH_", "");
                setSellPrice("FLAWED_" + baseKey, price * 64, sender);
                setSellPrice("FINE_" + baseKey, price * 64 * 64, sender);
            }
        }
        SellMenu.config.save();
    }

    public void setSellPrice(String id, double price, CommandSender sender) {
        if (itemsManager.getItemByID(id) == null) {
            return;
        }
        SellMenu.config.set("prices." + id, price);
        sender.sendMessage(MiniMessageUtils.miniMessage("<green>Set <yellow><id><green> price to <gold><price>", Map.of("id", id, "price", StringUtils.getNumberFormat(price))));
    }

    public double getSellPrice(String id) {
        return SellMenu.config.getDouble("prices." + id, -1);
    }

    @Subcommand("mythic skill")
    @CommandPermission("cavecrawlers.admin.mythic")
    public void mythicSkill(Player sender, @SuggestWith(SkillIDCompletions.class) String skill) {
        if (plugin.getMythicBukkit() == null) {
            sender.sendMessage("MythicBukkit not found!");
            return;
        }
        plugin.getMythicBukkit().getAPIHelper().castSkill(sender, skill, sender.getLocation());
    }

    @Subcommand("mythic addSpawner")
    @CommandPermission("cavecrawlers.admin.mythic")
    public void mythicAddSpawner(Player sender, @SuggestWith(MobIDCompletions.class) String skill) {
        plugin.getMythicBukkit().getAPIHelper().castSkill(sender, skill, sender.getLocation());
    }

    @Subcommand("altar create")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarCreate(Player sender, String altarName) {
        ItemInfo itemInfo = itemsManager.getItemFromItemStackSafe(sender.getInventory().getItemInMainHand());
        if (itemInfo == null) {
            sender.sendMessage("§cERROR! You must hold the summoning item!");
            return;
        }
        Altar altar = new Altar();
        altar.setItemToSpawn(itemInfo);
        altar.setSpawnLocation(sender.getLocation());
        altarManager.registerAltar(altarName, altar);
        altarManager.updateAltar(altarName, altar);
        sender.sendMessage(ChatColor.GREEN + "Created Alter named %s".formatted(altarName));
    }

    @Subcommand("altar setSpawnLocation")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetSpawnLocation(Player sender, Altar altar) {
        altar.setSpawnLocation(sender.getLocation());
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set alter spawn for %s".formatted(altar.getId()));
    }

    @Subcommand("altar addSummonBlock")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarAddSummonBlock(Player sender, Altar altar) {
        Block block = sender.getTargetBlock(null, 10);
        sender.spawnParticle(Particle.FLAME, block.getLocation(), 100, 1, 1, 1, 0);
        altar.getAltarLocations().add(block.getLocation());
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success add summon block for %s".formatted(altar.getId()));
    }

    @Subcommand("altar setMaterial")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetMaterial(Player sender, Altar altar, Material material) {
        altar.setAltarMaterial(material);
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set alter material for %s".formatted(altar.getId()));
    }

    @Subcommand("altar setUsedMaterial")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetUsedMaterial(Player sender, Altar altar, Material material) {
        altar.setAlterUsedMaterial(material);
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set alter used material for %s".formatted(altar.getId()));
    }

    @Subcommand("altar setSpawnItem")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetSpawnItem(Player sender, Altar altar, @SuggestWith(ItemIDCompletions.class) String itemId) {
        ItemInfo itemInfo = itemsManager.getItemByID(itemId);
        altar.setItemToSpawn(itemInfo);
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set spawn item for %s".formatted(altar.getId()));
    }

    @Subcommand("altar setPointsPerItem")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetPointsPerItem(Player sender, Altar altar, int points) {
        altar.setPointsPerItem(points);
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set points per item for %s".formatted(altar.getId()));
    }

    @Subcommand("altar setAltarRechargeTime")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetAltarRechargeTime(Player sender, Altar altar, int time) {
        altar.setAltarRechargeTime(time);
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set altar recharge time for %s".formatted(altar.getId()));
    }

    @Subcommand("altar addSpawn")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarAddSpawn(Player sender, Altar altar, @SuggestWith(MobIDCompletions.class) String mob, double chance) {
        altar.getSpawns().add(new AltarDrop(chance, mob));
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success add spawn for %s to %s with chance %s".formatted(altar.getId(), mob, chance));
    }

    @Subcommand("altar setSpawn")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarSetSpawn(Player sender, Altar altar, int index, @SuggestWith(MobIDCompletions.class) String mob, double chance) {
        if (index < 0 || index >= altar.getSpawns().size()) {
            sender.sendMessage(ChatColor.RED + "Invalid index!");
            return;
        }
        altar.getSpawns().set(index, new AltarDrop(chance, mob));
        altarManager.updateAltar(altar.getId(), altar);
        sender.sendMessage(ChatColor.GREEN + "Success set spawn for %s to %s with chance %s".formatted(altar.getId(), mob, chance));
    }

    @Subcommand("altar info")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarInfo(CommandSender sender, Altar altar) {
        // show the info in a pretty way
        ItemInfo spawnItem = altar.getItemToSpawn();
        String spawnItemName = spawnItem != null ? spawnItem.getFormattedName() : "None";
        String spawnItemId = spawnItem != null ? spawnItem.getID() : "NONE";
        Material altarMaterial = altar.getAltarMaterial() != null ? altar.getAltarMaterial() : Material.AIR;
        Material usedMaterial = altar.getAlterUsedMaterial() != null ? altar.getAlterUsedMaterial() : altarMaterial;
        Location spawnLoc = altar.getSpawnLocation();
        String spawnLocText = spawnLoc != null
                ? String.format("X: %.1f Y: %.1f Z: %.1f", spawnLoc.getX(), spawnLoc.getY(), spawnLoc.getZ())
                : "Not set";
        sender.sendMessage(MiniMessageUtils.miniMessage("""
                <yellow>Altar Info:
                <yellow>ID: <gold><id>
                <yellow>Item to Spawn: <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setspawnitem <id> <item_to_spawn_id>'><item_to_spawn></click></hover>
                <yellow>Altar Material: <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setmaterial <id> <material>'><material></click></hover>
                <yellow>Used Material: <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setusedmaterial <id> <used_material>'><used_material></click></hover>""", Map.of(
                "id", altar.getId(),
                "item_to_spawn", spawnItemName,
                "item_to_spawn_id", spawnItemId,
                "material", altarMaterial.name(),
                "used_material", usedMaterial.name()
        )));
        sender.sendMessage(MiniMessageUtils.miniMessage("""
                <yellow>Points Per Item: <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setpointsperitem <id> <points>'><points></click></hover>
                <yellow>Altar Recharge Time: <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setaltarrechargetime <id> <time>'><time></click></hover> ticks""", Map.of(
                "id", altar.getId(),
                "points", String.valueOf(altar.getPointsPerItem()),
                "time", String.valueOf(altar.getAltarRechargeTime())
        )));
        sender.sendMessage(MiniMessageUtils.miniMessage("<yellow>Spawns:"));
        int index = 0;
        for (AltarDrop spawn : altar.getSpawns()) {
            // <yellow><index>. <gold><mob><yellow> with <green><chance>%
            sender.sendMessage(MiniMessageUtils.miniMessage("""
                    <yellow>  <index>. <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setspawn <id> <index> <mob> <chance>'><mob></click></hover> <yellow>with <green><chance>%""", Map.of(
                    "index", String.valueOf(index),
                    "id", altar.getId(),
                    "mob", spawn.getValue(),
                    "chance", String.valueOf(spawn.getChance())
            )));
            index++;
        }
        // <green>Click to add spawn
        sender.sendMessage(MiniMessageUtils.miniMessage("""
                <hover:show_text:'<yellow>Click To Add'><click:suggest_command:'/cc altar addspawn <id> '><green><bold>Click to add spawn</click></hover>""", Map.of(
                "id", altar.getId()
        )));

        // show spawn locations count and click to show them
        sender.sendMessage(MiniMessageUtils.miniMessage("""
                <yellow>Altars Locations: <gold><count> <hover:show_text:'<yellow>Click To Show Locations'><click:suggest_command:'/cc altar showlocations <id>'><gold><bold>SHOW</click></hover>""", Map.of(
                "count", String.valueOf(altar.getAltarLocations().size()),
                "id", altar.getId()
        )));
        // show spawn location and click to edit
        sender.sendMessage(MiniMessageUtils.miniMessage("""
                <yellow>Spawn Location: <gold><hover:show_text:'<yellow>Click To Edit'><click:suggest_command:'/cc altar setspawnlocation <id>'><location></click></hover>""", Map.of(
                "location", spawnLocText,
                "id", altar.getId()
        )));
    }

    @Subcommand("altar showLocations")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarLocationsShow(Player sender, Altar altar) {
        sender.sendMessage("Locations are shown visually with fake blocks");
        for (Location altarLocation : altar.getAltarLocations()) {
            sender.sendBlockChange(altarLocation, Material.PINK_CONCRETE.createBlockData());
        }
        sender.sendBlockChange(altar.getSpawnLocation(), Material.YELLOW_CONCRETE.createBlockData());
    }

    @Subcommand("altar reset")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarReset(CommandSender sender, Altar altar) {
        altar.resetAltar();
        sender.sendMessage("Reset Altar!");
    }

    @Subcommand("altar disable")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarDisable(CommandSender sender, Altar altar) {
        altar.refundAltar();
        altar.disableAltar();
        sender.sendMessage("Disabled Altar!");
    }

    @Subcommand("altar resetAll")
    @CommandPermission("cavecrawlers.admin.altar")
    public void altarResetAll(CommandSender sender) {
        altarManager.reset();
        sender.sendMessage("Reset All Altars!");
    }

    @Subcommand("level send")
    @CommandPermission("cavecrawlers.admin.level")
    public void sendLevel(Player sender) {
        String playerId = sender.getUniqueId().toString();
        int level = levelconfigManager.getPlayerLevel(playerId);
        if (level > 0) {
            String colorName = levelconfigManager.getLevelColor(level);
            if (colorName != null) {
                try {
                    ChatColor levelColor = ChatColor.valueOf(colorName);
                    String levelMessage = ChatColor.GREEN + "Your current level is " + levelColor + level;
                    sender.sendMessage(levelMessage);
                } catch (IllegalArgumentException e) {
                    sender.sendMessage(ChatColor.RED + "Invalid color name found in configuration.");
                    e.printStackTrace();
                }
            } else {
                sender.sendMessage(ChatColor.RED + "Color name for level " + level + " is null.");
            }
        } else {
            sender.sendMessage(ChatColor.RED + "Your level is not set.");
        }
    }

    @Subcommand("level set lvl")
    @CommandPermission("cavecrawlers.admin.level")
    public void levelSetLevel(Player sender, int level) {
        String playerId = sender.getUniqueId().toString();
        String colorName = levelconfigManager.getLevelColor(level);
        if (colorName == null) {
            colorName = ChatColor.GRAY.name();
            levelconfigManager.setLevelColor(level, ChatColor.GRAY);
        }
        ChatColor levelColor = ChatColor.valueOf(colorName);
        levelconfigManager.setPlayerLevel(playerId, level);
        levelconfigManager.setLevelColor(level, levelColor);
        sender.sendMessage(ChatColor.GREEN + "Your level has been set to " + levelColor + level);
    }

    @Subcommand("level set color")
    @CommandPermission("cavecrawlers.admin.level")
    public void levelSetColor(Player sender, int level, ChatColor color) {
        levelconfigManager.setLevelColor(level, color);
        sender.sendMessage(ChatColor.GREEN + "Level color for level " + level + " has been set to " + color);
    }

    enum HelpCommandType {
        LINE,
        COMMAND,
        TITLE
    }
}
