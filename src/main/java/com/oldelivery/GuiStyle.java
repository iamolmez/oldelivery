package com.oldelivery;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;

public final class GuiStyle {
    private static GuiConfig config;
    private GuiStyle() { }
    public static void configure(GuiConfig guiConfig){config=guiConfig;}

    public static void decorate(Inventory inventory) {
        decorate(inventory,"unknown",null);
    }

    public static void decorate(Inventory inventory,String menu,Player player) {
        if(config!=null)config.styleItems(menu,inventory,player);
        if(config!=null&&!config.decoration(menu))return;
        ItemStack background = pane(config==null?Material.BLACK_STAINED_GLASS_PANE:config.background(menu), " ");
        ItemStack toolbar = pane(config==null?Material.GRAY_STAINED_GLASS_PANE:config.toolbar(menu), " ");
        int toolbarStart = inventory.getSize() >= 54 ? inventory.getSize() - 9 : inventory.getSize();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (inventory.getItem(slot) == null) inventory.setItem(slot, slot >= toolbarStart ? toolbar : background);
        }
    }

    public static ItemStack pane(Material material, String name) {
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name); meta.setLore(List.of()); item.setItemMeta(meta); return item;
    }

    public static void glow(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.addEnchant(Enchantment.UNBREAKING, 1, true); meta.addItemFlags(ItemFlag.HIDE_ENCHANTS); item.setItemMeta(meta);
    }

    public static String pretty(Material material) {
        return Arrays.stream(material.name().toLowerCase(java.util.Locale.ROOT).split("_"))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1)).collect(Collectors.joining(" "));
    }
}
