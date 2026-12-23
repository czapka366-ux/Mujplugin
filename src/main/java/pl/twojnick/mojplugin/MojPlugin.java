package pl.twojnick.mojplugin;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;

import java.util.*;

public class MojPlugin extends JavaPlugin implements CommandExecutor, Listener {

    private final Map<UUID, Long> pearlCooldowns = new HashMap<>();
    private final Map<UUID, Long> phoenixCooldowns = new HashMap<>();
    private final Map<UUID, Long> tridentCooldowns = new HashMap<>();
    private final Map<UUID, Long> boomerangCooldowns = new HashMap<>();
    private final Map<UUID, Long> stormPowderCooldowns = new HashMap<>();
    private final Map<UUID, Long> lightningBowCooldowns = new HashMap<>();
    private final Map<UUID, Set<UUID>> provokedEndermen = new HashMap<>();
    private final Map<UUID, SavedInventory> savedInventories = new HashMap<>();
    private final Map<UUID, ItemStack> thrownSkySpears = new HashMap<>();
    private final Set<UUID> areaMiningPlayers = new HashSet<>();
    private final String GUI_TITLE = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Epickie Itemy";
    private NamespacedKey itemKey;

    private record SavedInventory(ItemStack[] contents, ItemStack[] armor, ItemStack offhand) {}

    @Override
    public void onEnable() {
        itemKey = new NamespacedKey(this, "custom_item");
        if (getCommand("agui") != null) {
            getCommand("agui").setExecutor(this);
        }
        getServer().getPluginManager().registerEvents(this, this);

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                checkPassiveEffects(player);
            }
        }, 20L, 20L);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Tę komendę może wpisać tylko gracz!");
            return true;
        }
        openGui(player);
        return true;
    }

    private void openGui(Player player) {
        Inventory gui = Bukkit.createInventory(null, 54, GUI_TITLE);

        // Set Ducha (Ochrona 7 + trim kwarcu / Cisza)
        gui.setItem(0, createArmor(Material.NETHERITE_HELMET, "&bHełm Ducha", "duch_helm"));
        gui.setItem(1, createArmor(Material.NETHERITE_CHESTPLATE, "&bKlata Ducha", "duch_klata"));
        gui.setItem(2, createArmor(Material.NETHERITE_LEGGINGS, "&bSpodnie Ducha", "duch_spodnie"));
        gui.setItem(3, createArmor(Material.NETHERITE_BOOTS, "&bButy Ducha", "duch_buty"));
        gui.setItem(4, createCrown());

        // Zbroja Burzy
        gui.setItem(9, createStormArmor(Material.NETHERITE_HELMET, "&9&lHełm Burzy", "storm_helm", "silence"));
        gui.setItem(10, createStormArmor(Material.NETHERITE_CHESTPLATE, "&9&lNapierśnik Burzy", "storm_chest", "bolt"));
        gui.setItem(11, createStormArmor(Material.NETHERITE_LEGGINGS, "&9&lSpodnie Burzy", "storm_legs", "ward"));
        gui.setItem(12, createStormArmor(Material.NETHERITE_BOOTS, "&9&lButy Burzy", "storm_boots", "tide"));

        // Zbroja Cienia
        gui.setItem(13, createThemedArmor(Material.NETHERITE_HELMET, "&5&lHełm Cienia", "shadow_helm", "amethyst", "ward", "&7Pełny set: Noktowizja + Niewidzialność"));
        gui.setItem(14, createThemedArmor(Material.NETHERITE_CHESTPLATE, "&5&lNapierśnik Cienia", "shadow_chest", "amethyst", "ward", "&7Pełny set: Noktowizja + Niewidzialność"));
        gui.setItem(15, createThemedArmor(Material.NETHERITE_LEGGINGS, "&5&lSpodnie Cienia", "shadow_legs", "amethyst", "ward", "&7Pełny set: Noktowizja + Niewidzialność"));
        gui.setItem(16, createThemedArmor(Material.NETHERITE_BOOTS, "&5&lButy Cienia", "shadow_boots", "amethyst", "ward", "&7Pełny set: Noktowizja + Niewidzialność"));

        // Bronie i narzędzia
        gui.setItem(18, createCaveMinerPickaxe());
        gui.setItem(19, createDragonSword());
        gui.setItem(20, createExcalibur());
        gui.setItem(21, createSuperPickaxe());
        gui.setItem(22, createExplosiveBow());
        gui.setItem(23, createWaferTrident());
        gui.setItem(24, createHunterBoomerang());
        gui.setItem(25, createSkySpear());
        gui.setItem(26, createLightningBow());

        // Zbroja Słońca
        gui.setItem(27, createThemedArmor(Material.GOLDEN_HELMET, "&6&lHełm Słońca", "sun_helm", "gold", "dune", "&7Pełny set: Odporność na ogień + Regeneracja"));
        gui.setItem(28, createThemedArmor(Material.GOLDEN_CHESTPLATE, "&6&lNapierśnik Słońca", "sun_chest", "gold", "dune", "&7Pełny set: Odporność na ogień + Regeneracja"));
        gui.setItem(29, createThemedArmor(Material.GOLDEN_LEGGINGS, "&6&lSpodnie Słońca", "sun_legs", "gold", "dune", "&7Pełny set: Odporność na ogień + Regeneracja"));
        gui.setItem(30, createThemedArmor(Material.GOLDEN_BOOTS, "&6&lButy Słońca", "sun_boots", "gold", "dune", "&7Pełny set: Odporność na ogień + Regeneracja"));

        // Itemki pasywne / specjalne
        gui.setItem(36, createStrengthItem());
        gui.setItem(37, createAutoLootItem());
        gui.setItem(38, createKeepInvItem());
        gui.setItem(39, createPhoenixHeart());
        gui.setItem(40, createEndermanMask());
        gui.setItem(41, createStormPowder());

        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(GUI_TITLE)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        player.getInventory().addItem(clicked.clone());
        if (clicked.hasItemMeta() && clicked.getItemMeta().hasDisplayName()) {
            player.sendMessage(ChatColor.GREEN + "Otrzymałeś: " + clicked.getItemMeta().getDisplayName());
        }
    }

    private void applyTrim(ItemMeta meta, String materialKey, String patternKey) {
        if (!(meta instanceof ArmorMeta armorMeta)) return;
        TrimMaterial material = Registry.TRIM_MATERIAL.get(NamespacedKey.minecraft(materialKey));
        TrimPattern pattern = Registry.TRIM_PATTERN.get(NamespacedKey.minecraft(patternKey));
        if (material != null && pattern != null) {
            armorMeta.setTrim(new ArmorTrim(material, pattern));
        }
    }

    // --- TWORZENIE ITEMÓW ---

    private ItemStack createArmor(Material mat, String name, String id) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(name));
        meta.setLore(List.of(color("&fTrim: Kwarc • Wzór: Cisza")));
        meta.addEnchant(Enchantment.PROTECTION, 7, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        applyTrim(meta, "quartz", "silence");
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createThemedArmor(Material mat, String name, String id, String trimMat, String pattern, String bonusLore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(name));
        meta.setLore(List.of(color(bonusLore)));
        meta.addEnchant(Enchantment.PROTECTION, 6, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        applyTrim(meta, trimMat, pattern);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createStormArmor(Material mat, String name, String id, String pattern) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(name));
        meta.setLore(Arrays.asList(
                color("&8Stara, ciemnogranatowa zbroja"),
                color("&bPopękana błękitnymi żyłkami energii"),
                color("&7Pełny set: Szybkość 1 + Odporność 1")
        ));
        meta.addEnchant(Enchantment.PROTECTION, 6, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        applyTrim(meta, "diamond", pattern);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createEndermanMask() {
        ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&5&lMaska Endermana"));
        meta.setLore(Arrays.asList(
                color("&7Endermany nie atakują, dopóki"),
                color("&7nie uderzysz ich pierwszy")
        ));
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "enderman_mask");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createHunterBoomerang() {
        ItemStack item = new ItemStack(Material.IRON_HOE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&6&lBumerang Łowcy"));
        meta.setLore(Arrays.asList(
                color("&7Prawy przycisk: rzuca bumerang"),
                color("&7Zadaje obrażenia po drodze i wraca")
        ));
        meta.addEnchant(Enchantment.SHARPNESS, 4, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "hunter_boomerang");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createStormPowder() {
        ItemStack item = new ItemStack(Material.GUNPOWDER, 4);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&b&lProch Burzowy"));
        meta.setLore(Arrays.asList(
                color("&7Prawy przycisk: błysk i grzmot"),
                color("&7Odstrasza i odrzuca część mobów")
        ));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "storm_powder");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createSkySpear() {
        ItemStack item = new ItemStack(Material.TRIDENT);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&f&lWłócznia Nieba"));
        meta.setLore(Arrays.asList(
                color("&7Rzuć ją, a po trafieniu wróci"),
                color("&7do ręki właściciela")
        ));
        meta.addEnchant(Enchantment.LOYALTY, 3, true);
        meta.addEnchant(Enchantment.IMPALING, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "sky_spear");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createLightningBow() {
        ItemStack item = new ItemStack(Material.BOW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&9&lPiorunujący Łuk"));
        meta.setLore(Arrays.asList(
                color("&8Ciemne drewno oplecione srebrnymi żyłkami"),
                color("&bCo 10s cięciwa rozbłyska i strzela piorunem")
        ));
        meta.addEnchant(Enchantment.POWER, 5, true);
        meta.addEnchant(Enchantment.INFINITY, 1, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "lightning_bow");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCaveMinerPickaxe() {
        ItemStack item = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&3&lKilof Drwala Jaskiń"));
        meta.setLore(List.of(color("&7Kopie bloki w obszarze 3x3")));
        meta.addEnchant(Enchantment.EFFICIENCY, 6, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.FORTUNE, 3, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "cave_miner_pickaxe");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createDragonSword() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&5&lMiecz Smoka"));
        meta.setLore(Arrays.asList(color("&7Prawy przycisk: wystrzeliwuje perłę"), color("&7Cooldown: 5s")));
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "dragon_sword");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createExcalibur() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&e&lExcalibur"));
        meta.addEnchant(Enchantment.SHARPNESS, 7, true);
        meta.addEnchant(Enchantment.SMITE, 5, true);
        meta.addEnchant(Enchantment.BANE_OF_ARTHROPODS, 5, true);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
        meta.addEnchant(Enchantment.LOOTING, 3, true);
        meta.addEnchant(Enchantment.SWEEPING_EDGE, 3, true);
        meta.addEnchant(Enchantment.UNBREAKING, 3, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "excalibur");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createSuperPickaxe() {
        ItemStack item = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&6&lNetheritowy Kilof Bogów"));
        meta.addEnchant(Enchantment.EFFICIENCY, 10, true);
        meta.addEnchant(Enchantment.FORTUNE, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "super_pickaxe");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createExplosiveBow() {
        ItemStack item = new ItemStack(Material.BOW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&c&lWybuchowy Łuk"));
        meta.setLore(List.of(color("&7Strzały wybuchają i niszczą bloki (oprócz bedrocka)")));
        meta.addEnchant(Enchantment.INFINITY, 1, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "explosive_bow");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createWaferTrident() {
        ItemStack item = new ItemStack(Material.TRIDENT);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&b&lTrident Wafla"));
        meta.setLore(Arrays.asList(
                color("&7Prawy przycisk: Torpeda na suchym lądzie"),
                color("&7Działa bez wody i deszczu")
        ));
        meta.addEnchant(Enchantment.RIPTIDE, 3, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "wafer_trident");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPhoenixHeart() {
        ItemStack item = new ItemStack(Material.HEART_OF_THE_SEA);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&6&lSerce Feniksa"));
        meta.setLore(Arrays.asList(
                color("&7Prawy przycisk: pełne zdrowie"),
                color("&7Odrzuca wrogów w promieniu 5 kratek")
        ));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "phoenix_heart");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createStrengthItem() {
        ItemStack item = new ItemStack(Material.BLAZE_POWDER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&c&lTalizman Siły"));
        meta.setLore(List.of(color("&7Daje stałą Siłę 1, gdy jest trzymany w ręce")));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "strength_item");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createAutoLootItem() {
        ItemStack item = new ItemStack(Material.ENDER_CHEST);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&d&lMagiczny Zbieracz"));
        meta.setLore(List.of(color("&7Automatycznie zbiera itemy zabitych graczy do ekwipunku")));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "autoloot_item");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createKeepInvItem() {
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&a&lAmulet Zachowania Ekwipunku"));
        meta.setLore(List.of(color("&7Zapobiega utracie itemów po śmierci, gdy jest trzymany")));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "keepinv_item");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCrown() {
        ItemStack item = new ItemStack(Material.GOLDEN_HELMET);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&6&lKorona Władcy"));
        meta.setLore(Arrays.asList(
                color("&7Noszona na głowie zapewnia:"),
                color("&f- Szybkość 2"),
                color("&f- Odporność na ogień 1"),
     
