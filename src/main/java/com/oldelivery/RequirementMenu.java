package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RequirementMenu implements Listener {
    private record Input(String deliveryId, Material material, boolean points) { }
    private static final class Holder implements InventoryHolder {
        private final UUID playerId; private final String deliveryId; private Inventory inventory;
        private Holder(UUID playerId,String deliveryId){this.playerId=playerId;this.deliveryId=deliveryId;}
        @Override public @NotNull Inventory getInventory(){return inventory;}
    }

    private final OlDeliveryPlugin plugin;
    private final NamespacedKey materialKey;
    private final Map<UUID,Input> inputs=new HashMap<>();
    private final Map<UUID,List<ItemStack>> returns=new HashMap<>();

    public RequirementMenu(OlDeliveryPlugin plugin){this.plugin=plugin;materialKey=new NamespacedKey(plugin,"requirement_material");}

    public void open(Player player,Delivery delivery){
        Holder holder=new Holder(player.getUniqueId(),delivery.id);
        Inventory inv=Bukkit.createInventory(holder,plugin.gui().size("requirements",54),plugin.gui().title("requirements",player,plugin.languages().text(player,"requirement-manager-title","%id%",delivery.id)).replace("%id%",delivery.id));holder.inventory=inv;
        int slot=0;
        for(var entry:delivery.requirements.entrySet()){
            if(slot>=45)break;
            ItemStack display=delivery.requirementItems.getOrDefault(entry.getKey(),new ItemStack(entry.getKey())).clone();display.setAmount(Math.min(64,Math.max(1,entry.getValue())));
            ItemMeta meta=display.getItemMeta();List<String> lore=meta.hasLore()?new ArrayList<>(meta.getLore()):new ArrayList<>();
            lore.add(plugin.languages().text(player,"requirement-manager-info","%amount%",Integer.toString(entry.getValue()),"%points%",Integer.toString(plugin.getConfig().getInt("deliveries."+delivery.id+".contribution-points."+entry.getKey().name(),1))));
            lore.add(plugin.languages().text(player,"requirement-manager-controls"));meta.setLore(lore);meta.getPersistentDataContainer().set(materialKey,PersistentDataType.STRING,entry.getKey().name());display.setItemMeta(meta);inv.setItem(slot++,display);
        }
        for(int i=45;i<54;i++)if(i!=49)inv.setItem(i,pane());inv.setItem(49,item(Material.ARROW,plugin.languages().text(player,"editor-back")));ItemStack help=item(Material.HOPPER,plugin.languages().text(player,"requirement-add-help"));ItemMeta helpMeta=help.getItemMeta();helpMeta.setLore(List.of(plugin.languages().text(player,"requirement-add-help-lore")));help.setItemMeta(helpMeta);inv.setItem(53,help);GuiStyle.decorate(inv,"requirements",player);player.openInventory(inv);
    }

    @EventHandler public void click(InventoryClickEvent event){
        if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder)||!holder.playerId.equals(player.getUniqueId()))return;
        Delivery delivery=plugin.deliveries().find(holder.deliveryId);if(delivery==null)return;
        if(event.getRawSlot()>=54){
            if(event.isShiftClick()&&event.getCurrentItem()!=null&&!event.getCurrentItem().getType().isAir()){
                event.setCancelled(true);ItemStack sample=event.getCurrentItem().clone();Bukkit.getScheduler().runTask(plugin,()->{if(player.isOnline()&&player.getOpenInventory().getTopInventory().getHolder() instanceof Holder active&&active.deliveryId.equals(delivery.id)){add(delivery,sample);plugin.languages().send(player,"requirement-dropped");open(player,delivery);}});
            }
            return;
        }
        event.setCancelled(true);
        if(event.getRawSlot()==49){plugin.editorMenu().open(player,delivery);return;}
        ItemStack current=event.getCurrentItem();
        if(event.getRawSlot()<45&&current!=null&&current.hasItemMeta()){
            String name=current.getItemMeta().getPersistentDataContainer().get(materialKey,PersistentDataType.STRING);Material material=name==null?null:Material.matchMaterial(name);
            if(material!=null){
                if(event.getClick()==ClickType.DROP||event.getClick()==ClickType.CONTROL_DROP){remove(delivery,material);plugin.languages().send(player,"requirement-removed");open(player,delivery);return;}
                inputs.put(player.getUniqueId(),new Input(delivery.id,material,event.isRightClick()));player.closeInventory();plugin.languages().send(player,event.isRightClick()?"input-requirement-points":"input-requirement-amount","%material%",GuiStyle.pretty(material));return;
            }
        }
        ItemStack cursor=event.getCursor();if(event.getRawSlot()<45&&cursor!=null&&!cursor.getType().isAir())acceptNextTick(player,delivery,cursor.clone());
    }

    @EventHandler public void drag(InventoryDragEvent event){
        if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder)||!holder.playerId.equals(player.getUniqueId())||event.getRawSlots().stream().noneMatch(slot->slot<45))return;
        event.setCancelled(true);Delivery delivery=plugin.deliveries().find(holder.deliveryId);if(delivery!=null)acceptNextTick(player,delivery,event.getOldCursor().clone());
    }

    private void acceptNextTick(Player player,Delivery delivery,ItemStack original){
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!player.isOnline()||original.getType().isAir()||!(player.getOpenInventory().getTopInventory().getHolder() instanceof Holder holder)||!holder.deliveryId.equals(delivery.id))return;ItemStack cursor=player.getItemOnCursor();
            if(cursor==null||cursor.getType().isAir()||cursor.getAmount()!=original.getAmount()||!cursor.isSimilar(original))return;
            returns.computeIfAbsent(player.getUniqueId(),ignored->new ArrayList<>()).add(original.clone());player.setItemOnCursor(null);
            add(delivery,original);plugin.languages().send(player,"requirement-dropped");open(player,delivery);
        });
    }

    @EventHandler public void close(InventoryCloseEvent event){
        if(!(event.getPlayer() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder)||!holder.playerId.equals(player.getUniqueId()))return;
        List<ItemStack> items=returns.remove(player.getUniqueId());if(items==null)return;
        for(ItemStack stack:items){Map<Integer,ItemStack> overflow=player.getInventory().addItem(stack);overflow.values().forEach(left->player.getWorld().dropItemNaturally(player.getLocation(),left));}
    }

    private void add(Delivery delivery,ItemStack source){Material material=source.getType();int amount=Math.max(1,source.getAmount());delivery.requirements.put(material,amount);ItemStack template=source.clone();template.setAmount(1);delivery.requirementItems.put(material,template);String base="deliveries."+delivery.id+".";plugin.getConfig().set(base+"requirements."+material.name(),amount);plugin.getConfig().set(base+"requirement-items."+material.name(),template);if(!plugin.getConfig().contains(base+"contribution-points."+material.name()))plugin.getConfig().set(base+"contribution-points."+material.name(),1);plugin.deliveries().requirementsChanged(delivery);plugin.saveConfig();}
    private void remove(Delivery delivery,Material material){delivery.requirements.remove(material);delivery.requirementItems.remove(material);String base="deliveries."+delivery.id+".";plugin.getConfig().set(base+"requirements."+material.name(),null);plugin.getConfig().set(base+"requirement-items."+material.name(),null);plugin.getConfig().set(base+"contribution-points."+material.name(),null);plugin.deliveries().requirementsChanged(delivery);plugin.saveConfig();if(plugin.deliveries().stopIfInvalid(delivery))plugin.getLogger().warning("Active delivery '"+delivery.id+"' was stopped because its last requirement was removed.");}
    private ItemStack pane(){ItemStack item=new ItemStack(Material.GRAY_STAINED_GLASS_PANE);ItemMeta meta=item.getItemMeta();meta.setDisplayName(" ");item.setItemMeta(meta);return item;}
    private ItemStack item(Material material,String name){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);item.setItemMeta(meta);return item;}

    @SuppressWarnings("deprecation") @EventHandler public void chat(AsyncPlayerChatEvent event){Input input=inputs.remove(event.getPlayer().getUniqueId());if(input==null)return;event.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->apply(event.getPlayer(),input,event.getMessage().trim()));}
    private void apply(Player player,Input input,String value){Delivery delivery=plugin.deliveries().find(input.deliveryId());if(delivery==null)return;if(value.equalsIgnoreCase("cancel")||value.equalsIgnoreCase("iptal")){open(player,delivery);return;}try{int number=Integer.parseInt(value);if(number<0||(!input.points()&&number==0))throw new IllegalArgumentException();String base="deliveries."+delivery.id+".";if(input.points())plugin.getConfig().set(base+"contribution-points."+input.material().name(),number);else{delivery.requirements.put(input.material(),number);plugin.getConfig().set(base+"requirements."+input.material().name(),number);plugin.deliveries().requirementsChanged(delivery);}plugin.saveConfig();plugin.languages().send(player,"input-saved");}catch(Exception ignored){plugin.languages().send(player,"input-invalid");}open(player,delivery);}
}
