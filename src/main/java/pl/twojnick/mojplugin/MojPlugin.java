package pl.twojnick.mojplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

public class MojPlugin extends JavaPlugin implements CommandExecutor, Listener {

    private final Map<UUID, Long> pearlCooldowns = new HashMap<>();
    private final Map<UUID, Long> phoenixCooldowns = new HashMap<>();
    private final Map<UUID, SavedInventory> savedInventories = new HashMap<>();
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
        Inventory gui = Bukkit.createInventory(null, 27, GUI_TITLE);

        // Set Ducha (Ochrona 7)
        gui.setItem(0, createArmor(Material.NETHERITE_HELMET, "&bHełm Ducha", "duch_helm"));
        gui.setItem(1, createArmor(Material.NETHERITE_CHESTPLATE, "&bKlata Ducha", "duch_klata"));
        gui.setItem(2, createArmor(Material.NETHERITE_LEGGINGS, "&bSpodnie Ducha", "duch_spodnie"));
        gui.setItem(3, createArmor(Material.NETHERITE_BOOTS, "&bButy Ducha", "duch_buty"));

        // Korona
        gui.setItem(4, createCrown());

        // Bronie i narzędzia
        gui.setItem(9, createCaveMinerPickaxe());
        gui.setItem(10, createDragonSword());
        gui.setItem(11, createExcalibur());
        gui.setItem(12, createSuperPickaxe());
        gui.setItem(13, createExplosiveBow());
        gui.setItem(14, createWaferTrident());

        // Itemki pasywne / specjalne
        gui.setItem(15, createStrengthItem());
        gui.setItem(16, createAutoLootItem());
        gui.setItem(17, createKeepInvItem());
        gui.setItem(22, createPhoenixHeart());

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
        if ("crown".equals(getItemId(player.getInventory().getHelmet()))) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 1, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 2, false, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 60, 0, false, false));
        }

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
        ItemStack item = event.getItem();
        String id = getItemId(item);
        if (id == null) return;

        long now = System.currentTimeMillis();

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

            double maxHealth = player.getMaxHealth();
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

        if ("wafer_trident".equals(id) && !player.isInWaterOrRain()) {
            // Torpeda na suchym lądzie: nadaj pęd w kierunku patrzenia i krótki cooldown
            long last = pearlCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < 1500) return;
            pearlCooldowns.put(player.getUniqueId(), now);

            Vector boost = player.getLocation().getDirection().normalize().multiply(2.4);
            boost.setY(Math.max(0.45, boost.getY() + 0.35));
            player.setVelocity(boost);
            player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 1.0F, 1.0F);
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
                    for (int dz = -1; dz <= 1; dz++) {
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
        loc.getWorld().createExplosion(loc, 4.0F, false, true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();

        // 1. Amulet Zachowania Ekwipunku — zapisz ekwipunek i wyczyść dropy, żeby zwrócić po odrodzeniu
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
