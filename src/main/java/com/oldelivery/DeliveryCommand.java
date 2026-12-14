package com.oldelivery;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public final class DeliveryCommand implements CommandExecutor, TabCompleter {
    private final OlDeliveryPlugin plugin;
    public DeliveryCommand(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        boolean turkish = turkish(sender,label);
        if (sender instanceof Player player && ((turkish && label.equalsIgnoreCase("delivery")) || (!turkish && label.equalsIgnoreCase("teslimat")))) {
            plugin.languages().send(sender,"wrong-language-command","%command%",turkish?"teslimat":"delivery");return true;
        }
        if(args.length==0){if(sender instanceof Player player)plugin.menu().open(player);else plugin.languages().send(sender,"command-player-only");return true;}
        AdminCommandAction action=AdminCommandAction.parse(turkish,args[0]);
        if(action==AdminCommandAction.TOWN){if(sender instanceof Player player)plugin.menu().openTown(player);else plugin.languages().send(sender,"command-player-only");return true;}
        if(action==AdminCommandAction.UNKNOWN){plugin.languages().send(sender,"command-help","%command%",label);return true;}
        if(!sender.hasPermission("oldelivery.admin")){plugin.languages().send(sender,"no-permission");return true;}
        if(action==AdminCommandAction.ADMIN){if(sender instanceof Player player)plugin.dashboard().open(player);else plugin.languages().send(sender,"command-player-only");return true;}
        if(action==AdminCommandAction.NPC){if(sender instanceof Player player)plugin.npcMenu().open(player);else plugin.languages().send(sender,"command-player-only");return true;}
        if(action==AdminCommandAction.RELOAD){plugin.reloadGui();plugin.spawnConfiguredNpc();plugin.languages().send(sender,"gui-reloaded");return true;}
        if(action==AdminCommandAction.LIST){listDeliveries(sender,args.length>1?args[1]:"");return true;}
        if(action==AdminCommandAction.CATEGORY_LIST){listCategories(sender);return true;}
        if(args.length<2){plugin.languages().send(sender,"command-id-required");return true;}
        if(action==AdminCommandAction.CATEGORY_START){
            String id=args[1];if(!plugin.categories().exists(id)){plugin.languages().send(sender,"command-category-not-found","%id%",id);return true;}
            Delivery selected=plugin.categories().start(id);plugin.languages().send(sender,selected==null?"category-no-eligible":"category-started","%id%",selected==null?id:selected.id);audit(sender,"command category-start "+id);return true;
        }
        Delivery delivery=plugin.deliveries().find(args[1]);
        if(delivery==null){plugin.languages().send(sender,"command-delivery-not-found","%id%",args[1]);return true;}
        switch(action){
            case START->start(sender,delivery);
            case STOP->{if(plugin.deliveries().stop(delivery)){plugin.languages().send(sender,"command-delivery-stopped","%id%",delivery.id);audit(sender,"command stop "+delivery.id);}else plugin.languages().send(sender,"command-delivery-not-active","%id%",delivery.id);}
            case ENABLE->setEnabled(sender,delivery,true);
            case DISABLE->setEnabled(sender,delivery,false);
            case STATUS->status(sender,delivery);
            default->plugin.languages().send(sender,"command-help","%command%",label);
        }
        return true;
    }

    private void start(CommandSender sender,Delivery delivery){
        if(delivery.active){plugin.languages().send(sender,"command-delivery-already-active","%id%",delivery.id);return;}
        if(!plugin.getConfig().getBoolean("deliveries."+delivery.id+".enabled",true)){plugin.languages().send(sender,"command-delivery-disabled","%id%",delivery.id);return;}
        if(plugin.deliveries().start(delivery)){plugin.languages().send(sender,"command-delivery-started","%id%",delivery.id);audit(sender,"command start "+delivery.id);}
        else plugin.languages().send(sender,plugin.deliveries().startProblemMessage(delivery),"%id%",delivery.id);
    }

    private void setEnabled(CommandSender sender,Delivery delivery,boolean enabled){
        plugin.getConfig().set("deliveries."+delivery.id+".enabled",enabled);
        if(!enabled)plugin.deliveries().stop(delivery);
        plugin.saveConfig();
        plugin.languages().send(sender,enabled?"command-delivery-enabled":"command-delivery-disabled-success","%id%",delivery.id);
        audit(sender,"command "+(enabled?"enable ":"disable ")+delivery.id);
    }

    private void status(CommandSender sender,Delivery delivery){
        boolean enabled=plugin.getConfig().getBoolean("deliveries."+delivery.id+".enabled",true);
        plugin.languages().send(sender,"command-delivery-status","%id%",delivery.id,"%enabled%",plugin.languages().text(sender,enabled?"yes":"no"),"%active%",plugin.languages().text(sender,delivery.active?"yes":"no"),"%type%",delivery.type.name(),"%period%",plugin.deliveries().period(delivery));
    }

    private void listDeliveries(CommandSender sender,String rawFilter){
        String filter=rawFilter.toLowerCase(Locale.ROOT);Predicate<Delivery> predicate=switch(filter){
            case "active","aktif"->delivery->delivery.active;
            case "enabled","acik"->delivery->plugin.getConfig().getBoolean("deliveries."+delivery.id+".enabled",true);
            case "disabled","kapali"->delivery->!plugin.getConfig().getBoolean("deliveries."+delivery.id+".enabled",true);
            default->delivery->true;
        };
        List<String> ids=plugin.deliveries().all().stream().filter(predicate).map(delivery->delivery.id).sorted().toList();
        String shown=String.join(", ",ids.stream().limit(40).toList());if(ids.size()>40)shown+=", ...";
        plugin.languages().send(sender,"command-delivery-list","%items%",shown.isBlank()?"-":shown,"%amount%",Integer.toString(ids.size()));
    }

    private void listCategories(CommandSender sender){List<String> ids=plugin.categories().ids().stream().sorted().toList();plugin.languages().send(sender,"command-category-list","%items%",ids.isEmpty()?"-":String.join(", ",ids),"%amount%",Integer.toString(ids.size()));}
    private void audit(CommandSender sender,String action){if(sender instanceof Player player)plugin.audit().log(player,action);else plugin.getLogger().info(sender.getName()+" -> "+action);}
    private boolean turkish(CommandSender sender,String label){
        CommandLanguageMode mode=CommandLanguageMode.parse(plugin.getConfig().getString("command-language","AUTO"));
        return mode.turkish(sender instanceof Player,plugin.languages().language(sender),label);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender,@NotNull Command command,@NotNull String alias,@NotNull String[] args){
        boolean turkish=turkish(sender,alias);List<String> options=new ArrayList<>();
        if(args.length==1){if(sender instanceof Player)options.add(AdminCommandAction.TOWN.word(turkish));if(sender.hasPermission("oldelivery.admin"))for(AdminCommandAction action:AdminCommandAction.values())if(action!=AdminCommandAction.UNKNOWN&&action!=AdminCommandAction.TOWN)options.add(action.word(turkish));return filter(options,args[0]);}
        if(args.length!=2||!sender.hasPermission("oldelivery.admin"))return List.of();
        AdminCommandAction action=AdminCommandAction.parse(turkish,args[0]);
        if(action==AdminCommandAction.CATEGORY_START)return filter(plugin.categories().ids(),args[1]);
        if(action==AdminCommandAction.LIST)return filter(turkish?List.of("tumu","aktif","acik","kapali"):List.of("all","active","enabled","disabled"),args[1]);
        if(List.of(AdminCommandAction.START,AdminCommandAction.STOP,AdminCommandAction.ENABLE,AdminCommandAction.DISABLE,AdminCommandAction.STATUS).contains(action))return filter(plugin.deliveries().all().stream().map(delivery->delivery.id).toList(),args[1]);
        return List.of();
    }

    private List<String> filter(List<String> values,String typed){String value=typed.toLowerCase(Locale.ROOT);return values.stream().distinct().sorted().filter(option->option.toLowerCase(Locale.ROOT).startsWith(value)).limit(100).toList();}
}
