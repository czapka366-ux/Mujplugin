package pl.twojnick.mojplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class MojPlugin extends JavaPlugin implements TabCompleter {

    private NamespacedKey customItemKey;

    @Override
    public void onEnable() {
        this.customItemKey = new NamespacedKey(this, "custom_item");
        if (getCommand("dajitem") != null) {
            getCommand("dajitem").setExecutor(this);
            getCommand("dajitem").setTabCompleter(this);
        }
        getLogger().info("MojPlugin (przedmioty) wlaczony!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("dajitem")) {
            return false;
        }

        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "Uzycie: /dajitem <miecz|zbroja|kilof|kostium> [gracz]");
            return true;
        }

        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Nie znaleziono gracza.");
                return true;
            }
        } else {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Konsola musi podac nick gracza.");
                return true;
            }
            target = player;
        }

        String type = args[0].toLowerCase(Locale.ROOT);
        ItemStack item = createItem(type);
        if (item == null) {
            sender.sendMessage(ChatColor.RED + "Nieznany typ. Dostepne: miecz, zbroja, kilof, kostium");
            return true;
        }

        target.getInventory().addItem(item);
        sender.sendMessage(ChatColor.GREEN + "Nadano przedmiot " + type + " dla " + target.getName() + ".");
        return true;
    }

    private ItemStack createItem(String type) {
        return switch (type) {
            case "miecz" -> buildSword();
            case "zbroja" -> buildChestplate();
            case "kilof" -> buildPickaxe();
            case "kostium" -> buildCostumeHelmet();
            default -> null;
        };
    }

    private ItemStack buildSword() {
        ItemStack item = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.RED + "Miecz Ognia");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Wlasny przedmiot",
                ChatColor.GOLD + "+11 obrazen"
        ));
        meta.setCustomModelData(1001);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        AttributeModifier damage = new AttributeModifier(
                new NamespacedKey(this, "custom_sword_damage"),
                11.0,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND
        );
        meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, damage);
        meta.getPersistentDataContainer().set(customItemKey, PersistentDataType.STRING, "miecz_ognia");

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack buildChestplate() {
        ItemStack item = new ItemStack(Material.NETHERITE_CHESTPLATE);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.DARK_PURPLE + "Zbroja Cienia");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Wlasny pancerz",
                ChatColor.LIGHT_PURPLE + "+10 pancerza"
        ));
        meta.setCustomModelData(1002);
        meta.addEnchant(Enchantment.UNBREAKING, 3, true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        AttributeModifier armor = new AttributeModifier(
                new NamespacedKey(this, "custom_armor"),
                10.0,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.CHEST
        );
        meta.addAttributeModifier(Attribute.ARMOR, armor);
        meta.getPersistentDataContainer().set(customItemKey, PersistentDataType.STRING, "zbroja_cienia");

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack buildPickaxe() {
        ItemStack item = new ItemStack(Material.DIAMOND_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.AQUA + "Kilof Gornika");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Szybkie kopanie",
                ChatColor.AQUA + "Wydajnosc V"
        ));
        meta.setCustomModelData(1003);
        meta.addEnchant(Enchantment.EFFICIENCY, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 3, true);
        meta.getPersistentDataContainer().set(customItemKey, PersistentDataType.STRING, "kilof_gornika");

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack buildCostumeHelmet() {
        ItemStack item = new ItemStack(Material.LEATHER_HELMET);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.GOLD + "Kostium Dyni");
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Element kostiumu",
                ChatColor.YELLOW + "Podpina sie pod CustomModelData 1004"
        ));
        meta.setColor(Color.fromRGB(235, 120, 20));
        meta.setCustomModelData(1004);
        meta.getPersistentDataContainer().set(customItemKey, PersistentDataType.STRING, "kostium_dyni");

        item.setItemMeta(meta);
        return item;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("dajitem")) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> options = Arrays.asList("miecz", "zbroja", "kilof", "kostium");
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> result = new ArrayList<>();
            for (String opt : options) {
                if (opt.startsWith(prefix)) result.add(opt);
            }
            return result;
        }
        if (args.length == 2) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return names;
        }
        return List.of();
    }
}
