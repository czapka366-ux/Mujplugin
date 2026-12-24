package pl.twojnick.mojplugin;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class MojPlugin extends JavaPlugin implements CommandExecutor, Listener {

    private final Map<UUID, Long> pearlCooldowns = new HashMap<>();
    private final Map<UUID, Long> phoenixCooldowns = new HashMap<>();
    private final Map<UUID, Long> tridentCooldowns = new HashMap<>();
    private final Map<UUID, Long> boomerangCooldowns = new HashMap<>();
    private final Map<UUID, Long> stormPowderCooldowns = new HashMap<>();
    private final Map<UUID, Long> lightningBowCooldowns = new HashMap<>();
    private final Map<UUID, Long> rerollCooldowns = new HashMap<>();
    private final Map<UUID, Set<UUID>> provokedEndermen = new HashMap<>();
    private final Map<UUID, SavedInventory> savedInventories = new HashMap<>();
    private final Map<UUID, ItemStack> thrownSkySpears = new HashMap<>();
    private final Set<UUID> areaMiningPlayers = new HashSet<>();
    private final String guiTitle = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Epickie Itemy";
    private NamespacedKey itemKey;
    private NamespacedKey bonusDamageKey;

    private record SavedInventory(ItemStack[] contents, ItemStack[] armor, ItemStack offhand) {}

    @Override
    public void onEnable() {
        itemKey = new NamespacedKey(this, "custom_item");
        bonusDamageKey = new NamespacedKey(this, "bonus_damage_pct");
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
        Inventory gui = Bukkit.createInventory(null, 54, guiTitle);

        gui.setItem(0, createArmor(Material.NETHERITE_HELMET, "&bHełm Ducha", "duch_helm"));
        gui.setItem(1, createArmor(Material.NETHERITE_CHESTPLATE, "&bKlata Ducha", "duch_klata"));
        gui.setItem(2, createArmor(Material.NETHERITE_LEGGINGS, "&bSpodnie Ducha", "duch_spodnie"));
        gui.setItem(3, createArmor(Material.NETHERITE_BOOTS, "&bButy Ducha", "duch_buty"));
        gui.setItem(4, createCrown());

        gui.setItem(9, createStormArmor(Material.NETHERITE_HELMET, "&9&lHełm Burzy", "storm_helm", "silence"));
        gui.setItem(10, createStormArmor(Material.NETHERITE_CHESTPLATE, "&9&lNapierśnik Burzy", "storm_chest", "bolt"));
        gui.setItem(11, createStormArmor(Material.NETHERITE_LEGGINGS, "&9&lSpodnie Burzy", "storm_legs", "ward"));
        gui.setItem(12, createStormArmor(Material.NETHERITE_BOOTS, "&9&lButy Burzy", "storm_boots", "tide"));

        gui.setItem(13, createThemedArmor(Material.NETHERITE_HELMET, "&5&lHełm Cienia", "shadow_helm", "amethyst", "ward", "&71 część = Noktowizja + Niewidzialność"));
        gui.setItem(14, createThemedArmor(Material.NETHERITE_CHESTPLATE, "&5&lNapierśnik Cienia", "shadow_chest", "amethyst", "ward", "&71 część = Noktowizja + Niewidzialność"));
        gui.setItem(15, createThemedArmor(Material.NETHERITE_LEGGINGS, "&5&lSpodnie Cienia", "shadow_legs", "amethyst", "ward", "&71 część = Noktowizja + Niewidzialność"));
        gui.setItem(16, createThemedArmor(Material.NETHERITE_BOOTS, "&5&lButy Cienia", "shadow_boots", "amethyst", "ward", "&71 część = Noktowizja + Niewidzialność"));

        gui.setItem(18, createCaveMinerPickaxe());
        gui.setItem(19, createDragonSword());
        gui.setItem(20, createExcalibur());
        gui.setItem(21, createSuperPickaxe());
        gui.setItem(22, createExplosiveBow());
        gui.setItem(23, createWaferTrident());
        gui.setItem(24, createHunterBoomerang());
        gui.setItem(25, createSkySpear());
        gui.setItem(26, createLightningBow());

        gui.setItem(27, createThemedArmor(Material.GOLDEN_HELMET, "&6&lHełm Słońca", "sun_helm", "gold", "dune", "&71 część = Odporność na ogień + Regeneracja"));
        gui.setItem(28, createThemedArmor(Material.GOLDEN_CHESTPLATE, "&6&lNapierśnik Słońca", "sun_chest", "gold", "dune", "&71 część = Odporność na ogień + Regeneracja"));
        gui.setItem(29, createThemedArmor(Material.GOLDEN_LEGGINGS, "&6&lSpodnie Słońca", "sun_legs", "gold", "dune", "&71 część = Odporność na ogień + Regeneracja"));
        gui.setItem(30, createThemedArmor(Material.GOLDEN_BOOTS, "&6&lButy Słońca", "sun_boots", "gold", "dune", "&71 część = Odporność na ogień + Regeneracja"));

        gui.setItem(36, createStrengthItem());
        gui.setItem(37, createAutoLootItem());
        gui.setItem(38, createKeepInvItem());
        gui.setItem(39, createPhoenixHeart());
        gui.setItem(40, createEndermanMask());
        gui.setItem(41, createStormPowder());
        gui.setItem(42, createDamageRollerItem());

        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(guiTitle)) return;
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
        try {
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Object matReg = registryClass.getField("TRIM_MATERIAL").get(null);
            Object patReg = registryClass.getField("TRIM_PATTERN").get(null);
            Method getMethod = matReg.getClass().getMethod("get", NamespacedKey.class);
            Object material = getMethod.invoke(matReg, NamespacedKey.minecraft(materialKey));
            Object pattern = getMethod.invoke(patReg, NamespacedKey.minecraft(patternKey));
            if (material != null && pattern != null) {
                armorMeta.setTrim(new ArmorTrim((TrimMaterial) material, (TrimPattern) pattern));
            }
        } catch (Exception ignored) {
        }
    }

    private ItemStack createDamageRollerItem() {
        ItemStack item = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        int pct = ThreadLocalRandom.current().nextInt(10, 100);
        meta.setDisplayName(color("&d&lLosownik Obrażeń"));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "damage_roller");
        meta.getPersistentDataContainer().set(bonusDamageKey, PersistentDataType.INTEGER, pct);
        updateRollerLore(meta, pct);
        item.setItemMeta(meta);
        return item;
    }

    private void updateRollerLore(ItemMeta meta, int pct) {
        meta.setLore(Arrays.asList(
                color("&7Prawy przycisk: losuje bonus obrażeń"),
                color("&eAktualny bonus: &c+" + pct + "% &7(zakres: 10%–99%)"),
                color("&7Trzymany w ręce zwiększa obrażenia w walce")
        ));
    }

    private ItemStack createArmor(Material mat, String name, String id) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
        meta.setDisplayName(color(name));
        meta.setLore(Arrays.asList(
                color("&8Stara, ciemnogranatowa zbroja"),
                color("&bPopękana błękitnymi żyłkami energii"),
                color("&71 część = Szybkość 1 + Odporność 1")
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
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
        if (meta == null) return item;
        meta.setDisplayName(color("&c&lTalizman Siły"));
        meta.setLore(List.of(color("&7Daje stałą Siłę 1, gdy jest trzymany w ręce")));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "strength_item");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createAutoLootItem() {
        ItemStack item = new ItemStack(Material.ENDER_CHEST);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(color("&d&lMagiczny Zbieracz"));
        meta.setLore(List.of(color("&7Automatycznie zbiera itemy zabitych graczy do ekwipunku")));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "autoloot_item");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createKeepInvItem() {
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(color("&a&lAmulet Zachowania Ekwipunku"));
        meta.setLore(List.of(color("&7Zapobiega utracie itemów po śmierci, gdy jest trzymany")));
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "keepinv_item");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCrown() {
        ItemStack item = new ItemStack(Material.GOLDEN_HELMET);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(color("&6&lKorona Władcy"));
        meta.setLore(Arrays.asList(
                color("&7Noszona na głowie zapewnia:"),
                color("&f- Szybkość 2"),
                color("&f- Odporność na ogień 1"),
                color("&f- Siła 2"),
                color("&f- Odporność 3"),
                color("&f- Szczęście 1")
        ));
        meta.setUnbreakable(true);
        meta.addEnchant(Enchantment.PROTECTION, 7, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "crown");
        item.setItemMeta(meta);
        return item;
    }

    private String getItemId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        return meta != null ? meta.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING) : null;
    }

    private int getBonusDamagePct(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        Integer pct = item.getItemMeta().getPersistentDataContainer().get(bonusDamageKey, PersistentDataType.INTEGER);
        return pct != null ? pct : 0;
    }

    private boolean hasAnyArmorWithPrefix(Player player, String prefix) {
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            String id = getItemId(piece);
            if (id != null && id.startsWith(prefix + "_")) {
                return true;
            }
        }
        return false;
    }

    private void sendActionBar(Player player, String message) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacy(message));
    }

    private void checkPassiveEffects(Player player) {
        if ("crown".equals(getItemId(player.getInventory().getHelmet()))) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 1, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 2, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 60, 0, false, false));
        }

        if (hasAnyArmorWithPrefix(player, "storm")) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 0, false, false));
        }

        if (hasAnyArmorWithPrefix(player, "shadow")) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 220, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 0, false, false));
        }

        if (hasAnyArmorWithPrefix(player, "sun")) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0, false, false));
        }

        String main = getItemId(player.getInventory().getItemInMainHand());
        String off = getItemId(player.getInventory().getItemInOffHand());
        if ("strength_item".equals(main) || "strength_item".equals(off)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0, false, false));
        }

        if ("lightning_bow".equals(main) || "lightning_bow".equals(off)) {
            long last = lightningBowCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (System.currentTimeMillis() - last >= 10000) {
                sendActionBar(player, color("&b&lPiorunujący Łuk: cięciwa rozbłyska błękitem (GOTOWY)!"));
            }
        }
    }

    @EventHandler
    public void onEndermanTarget(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof Enderman enderman)) return;
        if (!(event.getTarget() instanceof Player player)) return;

        if (!"enderman_mask".equals(getItemId(player.getInventory().getHelmet()))) return;
        Set<UUID> provoked = provokedEndermen.getOrDefault(player.getUniqueId(), Collections.emptySet());
        if (!provoked.contains(enderman.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        String id = getItemId(item);
        if (id == null) return;

        long now = System.currentTimeMillis();

        if ("damage_roller".equals(id) && item != null) {
            event.setCancelled(true);
            long last = rerollCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 1000) return;
            rerollCooldowns.put(player.getUniqueId(), now);

            int rolled = ThreadLocalRandom.current().nextInt(10, 100);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.getPersistentDataContainer().set(bonusDamageKey, PersistentDataType.INTEGER, rolled);
                updateRollerLore(meta, rolled);
                item.setItemMeta(meta);
            }
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.4F);
            sendActionBar(player, color("&dWylosowano bonus obrażeń: &c+" + rolled + "%"));
            return;
        }

        if ("dragon_sword".equals(id)) {
            long last = pearlCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 5000) {
                long left = (5000 - (now - last)) / 1000 + 1;
                player.sendMessage(ChatColor.RED + "Poczekaj jeszcze " + left + "s!");
                return;
            }
            pearlCooldowns.put(player.getUniqueId(), now);
            player.launchProjectile(EnderPearl.class);
            return;
        }

        if ("phoenix_heart".equals(id)) {
            event.setCancelled(true);
            long last = phoenixCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 10000) {
                long left = (10000 - (now - last)) / 1000 + 1;
                player.sendMessage(ChatColor.GOLD + "Serce Feniksa odnowi się za " + left + "s!");
                return;
            }
            phoenixCooldowns.put(player.getUniqueId(), now);

            var attr = player.getAttribute(Attribute.MAX_HEALTH);
            double maxHealth = attr != null ? attr.getValue() : 20.0;
            player.setHealth(maxHealth);
            player.playSound(player.getLocation(), Sound.ITEM_TOTEM_USE, 1.0F, 1.2F);

            Vector origin = player.getLocation().toVector();
            for (Entity entity : player.getNearbyEntities(5.0, 5.0, 5.0)) {
                if (!(entity instanceof LivingEntity living) || entity.equals(player)) continue;
                Vector push = entity.getLocation().toVector().subtract(origin);
                if (push.lengthSquared() < 0.001) {
                    push = player.getLocation().getDirection();
                }
                push.setY(0.55).normalize().multiply(1.8);
                living.setVelocity(push);
            }
            player.sendMessage(ChatColor.GOLD + "Serce Feniksa przywróciło pełne zdrowie i odrzuciło wrogów!");
            return;
        }

        if ("wafer_trident".equals(id) && !player.isInWater() && !player.getWorld().hasStorm()) {
            long last = tridentCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 1500) return;
            tridentCooldowns.put(player.getUniqueId(), now);

            Vector boost = player.getLocation().getDirection().normalize().multiply(2.4);
            boost.setY(Math.max(0.45, boost.getY() + 0.35));
            player.setVelocity(boost);
            player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 1.0F, 1.0F);
            return;
        }

        if ("hunter_boomerang".equals(id)) {
            event.setCancelled(true);
            long last = boomerangCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 2500) return;
            boomerangCooldowns.put(player.getUniqueId(), now);
            launchBoomerang(player, item.clone());
            return;
        }

        if ("storm_powder".equals(id)) {
            event.setCancelled(true);
            long last = stormPowderCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 4000) {
                long left = (4000 - (now - last)) / 1000 + 1;
                player.sendMessage(ChatColor.AQUA + "Proch Burzowy odnowi się za " + left + "s!");
                return;
            }
            stormPowderCooldowns.put(player.getUniqueId(), now);
            if (item != null && item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            }
            launchStormPowder(player);
            return;
        }

        if ("sky_spear".equals(id) && item != null) {
            event.setCancelled(true);
            long last = tridentCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 1500) return;
            tridentCooldowns.put(player.getUniqueId(), now);

            ItemStack thrownCopy = item.clone();
            thrownCopy.setAmount(1);
            if (event.getHand() == EquipmentSlot.OFF_HAND) {
                player.getInventory().setItemInOffHand(null);
            } else {
                player.getInventory().setItemInMainHand(null);
            }

            Trident trident = player.launchProjectile(Trident.class, player.getLocation().getDirection().multiply(2.2));
            trident.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "sky_spear");
            thrownSkySpears.put(trident.getUniqueId(), thrownCopy);
            player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_THROW, 1.0F, 1.1F);
        }
    }

    private void launchBoomerang(Player owner, ItemStack stack) {
        Location start = owner.getEyeLocation().add(owner.getLocation().getDirection().multiply(0.8));
        Vector dir = owner.getLocation().getDirection().normalize();

        ArmorStand stand = owner.getWorld().spawn(start, ArmorStand.class, as -> {
            as.setInvisible(true);
            as.setMarker(true);
            as.setGravity(false);
            as.setSmall(true);
            if (as.getEquipment() != null) {
                as.getEquipment().setItemInMainHand(stack);
            }
            as.setRightArmPose(new EulerAngle(0, 0, Math.toRadians(90)));
        });

        owner.playSound(start, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.4F);

        new BukkitRunnable() {
            int ticks = 0;
            boolean returning = false;
            final Set<UUID> hitOnce = new HashSet<>();

            @Override
            public void run() {
                if (!owner.isOnline() || stand.isDead()) {
                    stand.remove();
                    cancel();
                    return;
                }

                ticks++;
                stand.setRightArmPose(new EulerAngle(0, ticks * 0.65, Math.toRadians(90)));

                if (ticks > 14) {
                    returning = true;
                }

                Location current = stand.getLocation();
                Vector step;
                if (!returning) {
                    step = dir.clone().multiply(0.95);
                } else {
                    Vector toOwner = owner.getEyeLocation().toVector().subtract(current.toVector());
                    if (toOwner.length() < 1.5 || ticks > 45) {
                        owner.getInventory().addItem(stack);
                        owner.playSound(owner.getLocation(), Sound.ITEM_TRIDENT_RETURN, 0.8F, 1.3F);
                        stand.remove();
                        cancel();
                        return;
                    }
                    step = toOwner.normalize().multiply(1.1);
                }

                stand.teleport(current.add(step));

                for (Entity entity : stand.getNearbyEntities(1.3, 1.3, 1.3)) {
                    if (!(entity instanceof LivingEntity living) || entity.equals(owner)) continue;
                    if (hitOnce.add(living.getUniqueId())) {
                        living.damage(7.0, owner);
                        owner.playSound(current, Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.8F, 1.2F);
                    }
                }
            }
        }.runTaskTimer(this, 1L, 1L);
    }

    private void launchStormPowder(Player owner) {
        Snowball proj = owner.launchProjectile(Snowball.class, owner.getLocation().getDirection().multiply(1.5));
        proj.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "storm_powder_proj");
        owner.playSound(owner.getLocation(), Sound.ENTITY_SNOWBALL_THROW, 1.0F, 0.7F);
    }

    @EventHandler
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        String id = getItemId(event.getBow());
        if ("explosive_bow".equals(id)) {
            event.getProjectile().getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "explosive_arrow");
        } else if ("lightning_bow".equals(id)) {
            long now = System.currentTimeMillis();
            long last = lightningBowCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last >= 10000) {
                lightningBowCooldowns.put(player.getUniqueId(), now);
                event.getProjectile().getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "lightning_arrow");
                player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5F, 1.8F);
            }
        }
    }

    @EventHandler
    public void onArrowHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof Snowball ball
                && "storm_powder_proj".equals(ball.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING))) {
            Location loc = ball.getLocation();
            if (loc.getWorld() != null) {
                loc.getWorld().strikeLightningEffect(loc);
                loc.getWorld().playSound(loc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.5F, 0.9F);
                for (Entity entity : loc.getWorld().getNearbyEntities(loc, 6.0, 6.0, 6.0)) {
                    if (entity instanceof Monster monster) {
                        Vector away = monster.getLocation().toVector().subtract(loc.toVector());
                        if (away.lengthSquared() < 0.01) away = new Vector(1, 0.4, 0);
                        monster.setVelocity(away.setY(0.6).normalize().multiply(1.9));
                        monster.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 1));
                    }
                }
            }
            return;
        }

        if (event.getEntity() instanceof Trident trident
                && "sky_spear".equals(trident.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING))) {
            ItemStack saved = thrownSkySpears.remove(trident.getUniqueId());
            if (trident.getShooter() instanceof Player player && player.isOnline()) {
                ItemStack copy = saved != null ? saved.clone() : createSkySpear();
                trident.remove();
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (player.isOnline()) {
                        player.getInventory().addItem(copy);
                        player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_RETURN, 0.9F, 1.2F);
                    }
                }, 15L);
            }
            return;
        }

        if (!(event.getEntity() instanceof Arrow arrow)) return;
        String id = arrow.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        Location loc = arrow.getLocation();
        if (loc.getWorld() == null) return;
        if ("explosive_arrow".equals(id)) {
            arrow.remove();
            loc.getWorld().createExplosion(loc, 4.0F, false, true);
        } else if ("lightning_arrow".equals(id)) {
            arrow.remove();
            loc.getWorld().strikeLightning(loc);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            if (event.getEntity() instanceof Enderman enderman) {
                provokedEndermen.computeIfAbsent(player.getUniqueId(), k -> new HashSet<>()).add(enderman.getUniqueId());
            }

            int bonusPct = Math.max(
                    getBonusDamagePct(player.getInventory().getItemInMainHand()),
                    getBonusDamagePct(player.getInventory().getItemInOffHand())
            );
            if (bonusPct > 0) {
                event.setDamage(event.getDamage() * (1.0 + (bonusPct / 100.0)));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (areaMiningPlayers.contains(player.getUniqueId())) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!"cave_miner_pickaxe".equals(getItemId(tool))) return;

        Block center = event.getBlock();
        BlockFace face = getTargetFace(player);
        areaMiningPlayers.add(player.getUniqueId());

        try {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1;  dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        if (face == BlockFace.NORTH || face == BlockFace.SOUTH) {
                            if (dz != 0) continue;
                        } else if (face == BlockFace.EAST || face == BlockFace.WEST) {
                            if (dx != 0) continue;
                        } else {
                            if (dy != 0) continue;
                        }

                        Block target = center.getRelative(dx, dy, dz);
                        Material type = target.getType();
                        if (type == Material.AIR || type == Material.BEDROCK || type.getHardness() < 0) continue;

                        BlockBreakEvent subEvent = new BlockBreakEvent(target, player);
                        Bukkit.getPluginManager().callEvent(subEvent);
                        if (!subEvent.isCancelled()) {
                            target.breakNaturally(tool);
                        }
                    }
                }
            }
        } finally {
            areaMiningPlayers.remove(player.getUniqueId());
        }
    }

    private BlockFace getTargetFace(Player player) {
        List<Block> lastTwo = player.getLastTwoTargetBlocks(null, 6);
        if (lastTwo.size() == 2) {
            return lastTwo.get(1).getFace(lastTwo.get(0));
        }
        return BlockFace.UP;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();

        String main = getItemId(dead.getInventory().getItemInMainHand());
        String off = getItemId(dead.getInventory().getItemInOffHand());
        if ("keepinv_item".equals(main) || "keepinv_item".equals(off)) {
            ItemStack[] storage = cloneArray(dead.getInventory().getStorageContents());
            ItemStack[] armor = cloneArray(dead.getInventory().getArmorContents());
            ItemStack offhand = dead.getInventory().getItemInOffHand().clone();

            savedInventories.put(dead.getUniqueId(), new SavedInventory(storage, armor, offhand));
            event.getDrops().clear();
            event.setKeepInventory(false);
            dead.sendMessage(ChatColor.GREEN + "Twój amulet zachowa ekwipunek po odrodzeniu!");
            return;
        }

        Player killer = dead.getKiller();
        if (killer != null) {
            boolean hasAutoLoot = false;
            for (ItemStack item : killer.getInventory().getContents()) {
                if ("autoloot_item".equals(getItemId(item))) {
                    hasAutoLoot = true;
                    break;
                }
            }
            if (hasAutoLoot) {
                for (ItemStack drop : new ArrayList<>(event.getDrops())) {
                    HashMap<Integer, ItemStack> leftOver = killer.getInventory().addItem(drop);
                    if (!leftOver.isEmpty()) {
                        leftOver.values().forEach(i -> killer.getWorld().dropItemNaturally(killer.getLocation(), i));
                    }
                }
                event.getDrops().clear();
                killer.sendMessage(ChatColor.LIGHT_PURPLE + "Przedmioty pokonanego gracza trafiły do Twojego ekwipunku!");
            }
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        SavedInventory saved = savedInventories.remove(player.getUniqueId());
        if (saved == null) return;

        Bukkit.getScheduler().runTask(this, () -> {
            player.getInventory().setStorageContents(saved.contents());
            player.getInventory().setArmorContents(saved.armor());
            player.getInventory().setItemInOffHand(saved.offhand());
            player.sendMessage(ChatColor.GREEN + "Przywrócono Twój ekwipunek dzięki Amuletowi Zachowania Ekwipunku!");
        });
    }

    private ItemStack[] cloneArray(ItemStack[] source) {
        ItemStack[] copy = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i] != null ? source[i].clone() : null;
        }
        return copy;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
