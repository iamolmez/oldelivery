package com.oldelivery;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DeliveryExpansion extends PlaceholderExpansion {
    private static final Pattern TOP=Pattern.compile("^(?:delivery|competition)_(.+)_top_([1-9][0-9]*)_(name|uuid|points)$",Pattern.CASE_INSENSITIVE);
    private static final List<String> DELIVERY_METRICS=List.of("remaining_minutes","requirements_count","progress_percent","player_points","player_rank","total_points","total_items","started_at","ends_at","participants","competition","enabled","remaining","season","period","active","name","type");
    private static final List<String> CATEGORY_METRICS=List.of("repeat_protection","last_executed","last_selected","schedule_mode","eligible_count","entry_count","month_days","weekdays","enabled","times");
    private final OlDeliveryPlugin plugin;
    public DeliveryExpansion(OlDeliveryPlugin plugin){this.plugin=plugin;}
    @Override public @NotNull String getIdentifier(){return "oldelivery";}
    @Override public @NotNull String getAuthor(){return "OlPlugins";}
    @Override public @NotNull String getVersion(){return plugin.getPluginMeta().getVersion();}
    @Override public boolean persist(){return true;}

    @Override public @Nullable String onRequest(OfflinePlayer offline,@NotNull String raw){
        if(!plugin.feature("placeholderapi"))return "";String params=raw.toLowerCase(Locale.ROOT);UUID uuid=offline.getUniqueId();Player player=offline.getPlayer();
        if(params.equals("contribution"))return Long.toString(plugin.dataStore().contribution(uuid));
        if(params.equals("weekly_streak"))return Integer.toString(plugin.dataStore().weeklyStreak(uuid));
        if(params.equals("history_count"))return Integer.toString(plugin.dataStore().history().size());
        if(params.equals("scheduler_catch_up_minutes"))return Integer.toString(plugin.getConfig().getInt("scheduler.catch-up-minutes",30));
        List<Delivery> relevant=player==null?plugin.deliveries().active():plugin.deliveries().active(player);
        if(params.equals("active_count"))return Integer.toString(relevant.size());
        String calendar=calendar(params);if(calendar!=null)return calendar;
        String category=category(params);if(category!=null)return category;
        Matcher top=TOP.matcher(params);if(top.matches()){Delivery delivery=find(top.group(1));if(delivery==null)return "";int rank=Integer.parseInt(top.group(2));List<Map.Entry<UUID,Integer>> ranking=ranking(delivery);if(rank>ranking.size())return top.group(3).equals("points")?"0":"";var entry=ranking.get(rank-1);return switch(top.group(3)){case "uuid"->entry.getKey().toString();case "points"->Integer.toString(entry.getValue());default->plugin.dataStore().playerName(entry.getKey());};}
        for(String prefix:List.of("delivery_","competition_"))if(params.startsWith(prefix))for(String metric:DELIVERY_METRICS){String suffix="_"+metric;if(params.endsWith(suffix)){Delivery delivery=find(params.substring(prefix.length(),params.length()-suffix.length()));return delivery==null?"":deliveryValue(delivery,metric,uuid,player);}}
        Delivery active=relevant.stream().findFirst().orElse(null);
        if(params.equals("active_id"))return active==null?"":active.id;
        if(params.startsWith("active_"))return active==null?emptyValue(params.substring(7)):deliveryValue(active,params.substring(7),uuid,player);
        if(params.equals("remaining_minutes"))return active==null?"0":deliveryValue(active,"remaining_minutes",uuid,player);
        if(params.equals("progress_percent"))return active==null?"0":deliveryValue(active,"progress_percent",uuid,player);
        return null;
    }

    private String deliveryValue(Delivery delivery,String metric,UUID uuid,Player player){return switch(metric){
        case "active"->Boolean.toString(delivery.active);case "enabled"->Boolean.toString(plugin.getConfig().getBoolean("deliveries."+delivery.id+".enabled",true));case "name"->name(delivery);case "type"->delivery.type.name();case "season"->Long.toString(delivery.seasonNumber);case "period"->plugin.deliveries().period(delivery);case "competition"->Boolean.toString(plugin.deliveries().competition(delivery));case "remaining_minutes"->delivery.endsAt==null?"-1":Long.toString(Math.max(0,Duration.between(Instant.now(),delivery.endsAt).toMinutes()));case "remaining"->remaining(delivery);case "participants"->Integer.toString(delivery.contributions.size());case "total_points"->Long.toString(delivery.contributions.values().stream().mapToLong(Integer::longValue).sum());case "total_items"->Long.toString(totalItems(delivery));case "player_points"->Integer.toString(delivery.contributions.getOrDefault(uuid,0));case "player_rank"->Integer.toString(rank(delivery,uuid));case "requirements_count"->Integer.toString(delivery.requirements.size());case "progress_percent"->Integer.toString(progress(delivery,uuid,player));case "started_at"->delivery.startedAt==null?"":delivery.startedAt.toString();case "ends_at"->delivery.endsAt==null?"":delivery.endsAt.toString();default->"";};}
    private String category(String params){if(!params.startsWith("category_"))return null;for(String categoryId:plugin.categories().ids().stream().sorted(java.util.Comparator.comparingInt(String::length).reversed()).toList()){String prefix="category_"+categoryId.toLowerCase(Locale.ROOT)+"_chance_";if(params.startsWith(prefix)){String requested=params.substring(prefix.length());String deliveryId=plugin.categories().entries(categoryId).keySet().stream().filter(value->value.equalsIgnoreCase(requested)).findFirst().orElse(null);return deliveryId==null?"0":String.format(Locale.US,"%.2f",plugin.categories().chance(categoryId,deliveryId));}}for(String metric:CATEGORY_METRICS){String suffix="_"+metric;if(!params.endsWith(suffix))continue;String id=params.substring(9,params.length()-suffix.length());if(!plugin.categories().exists(id))return "";String base="categories."+id+".";return switch(metric){case "enabled"->Boolean.toString(plugin.getConfig().getBoolean(base+"enabled",true));case "repeat_protection"->Boolean.toString(plugin.categories().repeatProtection(id));case "entry_count"->Integer.toString(plugin.categories().entries(id).size());case "eligible_count"->Integer.toString(plugin.categories().eligibleEntries(id).size());case "last_selected"->plugin.categories().lastSelected(id);case "last_executed"->plugin.getConfig().getString(base+"last-executed-slot","");case "schedule_mode"->plugin.getConfig().getString(base+"schedule.mode","WEEKLY");case "times"->String.join(",",plugin.getConfig().getStringList(base+"schedule.times"));case "weekdays"->String.join(",",plugin.getConfig().getStringList(base+"schedule.weekdays"));case "month_days"->plugin.getConfig().getIntegerList(base+"schedule.month-days").stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));default->"";};}return null;}
    private String calendar(String params){LocalDate today=LocalDate.now(zone());if(params.startsWith("calendar_today_")){MonthlyCalendarManager.Assignment value=plugin.monthlyCalendar().assignment(today);return assignmentValue(value,params.substring(15),today);}if(params.startsWith("calendar_next_")){LocalDate date=plugin.monthlyCalendar().nextDate(today);MonthlyCalendarManager.Assignment value=date==null?null:plugin.monthlyCalendar().assignment(date);return assignmentValue(value,params.substring(14),date);}return null;}
    private String assignmentValue(MonthlyCalendarManager.Assignment value,String metric,LocalDate date){if(metric.equals("date"))return date==null?"":date.toString();if(metric.equals("conflict"))return date==null?"NONE":plugin.monthlyCalendar().conflict(date).name();if(value==null)return "";return switch(metric){case "type"->value.type();case "id"->value.id();case "time"->value.time();default->"";};}
    private Delivery find(String id){return plugin.deliveries().all().stream().filter(delivery->delivery.id.equalsIgnoreCase(id)).findFirst().orElse(null);}
    private List<Map.Entry<UUID,Integer>> ranking(Delivery delivery){return delivery.contributions.entrySet().stream().sorted(Map.Entry.<UUID,Integer>comparingByValue().reversed().thenComparing(entry->entry.getKey().toString())).toList();}
    private int rank(Delivery delivery,UUID uuid){List<Map.Entry<UUID,Integer>> ranking=ranking(delivery);for(int i=0;i<ranking.size();i++)if(ranking.get(i).getKey().equals(uuid))return i+1;return 0;}
    private long totalItems(Delivery delivery){if(delivery.type==Delivery.Type.SHARED)return delivery.sharedProgress.values().stream().mapToLong(Integer::longValue).sum();return delivery.personalProgress.values().stream().flatMap(map->map.values().stream()).mapToLong(Integer::longValue).sum();}
    private int progress(Delivery delivery,UUID uuid,Player player){if(plugin.deliveries().competition(delivery))return 0;Map<org.bukkit.Material,Integer> values=delivery.type==Delivery.Type.SHARED?delivery.sharedProgress:delivery.personalProgress.getOrDefault(uuid,Map.of());int total=0,current=0;for(var entry:delivery.requirements.entrySet()){int target=player==null?entry.getValue():plugin.deliveries().target(delivery,player,entry.getKey());total+=target;current+=Math.min(target,values.getOrDefault(entry.getKey(),0));}return total<=0?0:Math.min(100,current*100/total);}
    private String name(Delivery delivery){String language=plugin.getConfig().getString("default-language","en");return plugin.getConfig().getString("deliveries."+delivery.id+".name."+language,delivery.id);}
    private String remaining(Delivery delivery){String language=plugin.getConfig().getString("default-language","en");if(delivery.endsAt==null)return language.equalsIgnoreCase("tr")?"Sinirsiz":"Unlimited";return DurationText.format(Math.max(0,Duration.between(Instant.now(),delivery.endsAt).toMinutes()),language);}
    private java.time.ZoneId zone(){try{return java.time.ZoneId.of(plugin.getConfig().getString("timezone","Europe/Istanbul"));}catch(Exception ignored){return java.time.ZoneId.of("Europe/Istanbul");}}
    private String emptyValue(String metric){return List.of("active","enabled","competition").contains(metric)?"false":List.of("remaining_minutes","participants","total_points","total_items","player_points","player_rank","requirements_count","progress_percent","season").contains(metric)?"0":"";}
}
