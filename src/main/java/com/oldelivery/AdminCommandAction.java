package com.oldelivery;

enum AdminCommandAction {
    ADMIN("yonetim","admin"), TOWN("kasaba","town"), NPC("npc","npc"), RELOAD("yenile","reload"),
    START("baslat","start"), STOP("durdur","stop"), ENABLE("ac","enable"), DISABLE("kapat","disable"),
    CATEGORY_START("kategori-baslat","category-start"), LIST("liste","list"), CATEGORY_LIST("kategori-liste","category-list"),
    STATUS("durum","status"), UNKNOWN("","");

    private final String tr,en;
    AdminCommandAction(String tr,String en){this.tr=tr;this.en=en;}
    String word(boolean turkish){return turkish?tr:en;}
    static AdminCommandAction parse(boolean turkish,String raw){
        if(raw==null)return UNKNOWN;
        for(AdminCommandAction action:values())if(action!=UNKNOWN&&action.word(turkish).equalsIgnoreCase(raw))return action;
        return UNKNOWN;
    }
}
