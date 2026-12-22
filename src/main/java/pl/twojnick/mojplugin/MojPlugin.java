package pl.twojnick.mojplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class MojPlugin extends JavaPlugin implements CommandExecutor, Listener {

    private final Map<UUID, Long> pearlCooldowns = new HashMap<>();
    private final String GUI_TITLE = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Epickie Itemy";
    private NamespacedKey itemKey;

    @Override
    public void onEnable() {
        itemKey = new NamespacedKey(this, "custom_item");
        if (getCommand("agui") != null) {
            getCommand("agui").setExecutor(this);
        }
        getServer().getPluginManager().registerEvents(this, this);

        // Zadanie sprawdzające co sekundę trzymane itemy i koronę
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
        Inventory gui = Bukkit.createInventory(null, 27, GUI_TITLE);

        // Set Ducha (Ochrona 7)
        gui.setItem(0, createArmor(Material.NETHERITE_HELMET, "&bHełm Ducha", "duch_helm"));
        gui.setItem(1, createArmor(Material.NETHERITE_CHESTPLATE, "&bKlata Ducha", "duch_klata"));
        gui.setItem(2, createArmor(Material.NETHERITE_LEGGINGS, "&bSpodnie Ducha", "duch_spodnie"));
        gui.setItem(3, createArmor(Material.NETHERITE_BOOTS, "&bButy Ducha", "duch_buty"));

        // Korona
        gui.setItem(4, createCrown());

        // Bronie i narzędzia
        gui.setItem(10, createDragonSword());
        gui.setItem(11, createExcalibur());
        gui.setItem(12, createSuperPickaxe());
        gui.setItem(13, createExplosiveBow());

        // Itemki pasywne / specjalne
        gui.setItem(15, createStrengthItem());
        gui.setItem(16, createAutoLootItem());
        gui.setItem(17, createKeepInvItem());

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
        player.sendMessage(ChatColor.GREEN + "Otrzymałeś: " + clicked.getItemMeta().getDisplayName());
    }

    // --- TWORZENIE ITEMÓW ---

    private ItemStack createArmor(Material mat, String name, String id) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(name));
        meta.addEnchant(Enchantment.PROTECTION, 7, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id);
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
        meta.addEnchant(Enchantment.KNOCKBACK, 2, true);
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

    // --- MECHANIKI ---

    private String getItemId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
    }

    private void checkPassiveEffects(Player player) {
        // Korona na głowie
        if ("crown".equals(getItemId(player.getInventory().getHelmet()))) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 1, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 2, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 60, 0, false, false));
        }

        // Talizman Siły (główna lub druga ręka)
        String main = getItemId(player.getInventory().getItemInMainHand());
        String off = getItemId(player.getInventory().getItemInOffHand());
        if ("strength_item".equals(main) || "strength_item".equals(off)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0, false, false));
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!"dragon_sword".equals(getItemId(event.getItem()))) return;

        long now = System.currentTimeMillis();
        long last = pearlCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < 5000) {
            long left = (5000 - (now - last)) / 1000 + 1;
            player.sendMessage(ChatColor.RED + "Poczekaj jeszcze " + left + "s!");
            return;
        }

        pearlCooldowns.put(player.getUniqueId(), now);
        player.launchProjectile(EnderPearl.class);
    }

    @EventHandler
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if ("explosive_bow".equals(getItemId(event.getBow()))) {
            event.getProjectile().getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "explosive_arrow");
        }
    }

    @EventHandler
    public void onArrowHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        String id = arrow.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        if (!"explosive_arrow".equals(id)) return;

        Location loc = arrow.getLocation();
        arrow.remove();
        // Wybuch, który nie niszczy bedrocka (Minecraft domyślnie chroni bedrock przed eksplozją)
        loc.getWorld().createExplosion(loc, 4.0F, false, true);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();

        // 1. Zapobieganie utracie itemów (Amulet w głównej lub drugiej ręce)
        String main = getItemId(dead.getInventory().getItemInMainHand());
        String off = getItemId(dead.getInventory().getItemInOffHand());
        if ("keepinv_item".equals(main) || "keepinv_item".equals(off)) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            dead.sendMessage(ChatColor.GREEN + "Twój amulet uchronił Cię przed utratą przedmiotów!");
            return;
        }

        // 2. Automatyczne zbieranie itemów zabitego gracza przez zabójcę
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

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
