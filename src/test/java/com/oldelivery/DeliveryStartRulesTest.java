package com.oldelivery;

public final class DeliveryStartRulesTest {
    public static void main(String[] args) {
        expect(DeliveryStartRules.Problem.NO_REQUIREMENTS, DeliveryStartRules.validate(0, false, true));
        expect(DeliveryStartRules.Problem.NO_REQUIREMENTS, DeliveryStartRules.validate(0, true, false));
        expect(DeliveryStartRules.Problem.TOWNY_UNAVAILABLE, DeliveryStartRules.validate(1, true, false));
        expect(DeliveryStartRules.Problem.NONE, DeliveryStartRules.validate(1, false, false));
        expect(DeliveryStartRules.Problem.NONE, DeliveryStartRules.validate(2, true, true));
        expectText("command-delivery-already-active",DeliveryStartRules.messageKey(true,true,DeliveryStartRules.Problem.NONE));
        expectText("command-delivery-disabled",DeliveryStartRules.messageKey(false,false,DeliveryStartRules.Problem.NONE));
        expectText("delivery-start-no-requirements",DeliveryStartRules.messageKey(false,true,DeliveryStartRules.Problem.NO_REQUIREMENTS));
        expectText("delivery-start-towny-required",DeliveryStartRules.messageKey(false,true,DeliveryStartRules.Problem.TOWNY_UNAVAILABLE));
        expectText("Kalan: %minutes%", DurationMessageMigration.migrate("Kalan: %minutes% dakika"));
        expectText("1 gün", DurationText.format(1440, "tr"));
        expectText("Kalan: 1 gün", DurationMessageMigration.migrate("Kalan: %minutes% dakika").replace("%minutes%", DurationText.format(1440, "tr")));
        expectText("Ends in: %minutes%", DurationMessageMigration.migrate("Ends in: %minutes% minutes"));
        expectText("Kalan: %minutes% &7 kaldı", DurationMessageMigration.migrate("Kalan: %minutes% &7dakika kaldı"));
        expectText("Süre: %minutes%", DurationMessageMigration.migrate("Süre: %minutes%"));
        expectBoolean(true,SeasonRules.shouldAutoRenew(true,true,false,true));
        expectBoolean(false,SeasonRules.shouldAutoRenew(false,true,false,true));
        expectBoolean(false,SeasonRules.shouldAutoRenew(true,false,false,true));
        expectBoolean(false,SeasonRules.shouldAutoRenew(true,true,true,true));
        expectBoolean(false,SeasonRules.shouldAutoRenew(true,true,false,false));
        java.util.Map<String,Integer> weights=new java.util.LinkedHashMap<>();weights.put("a",1);weights.put("b",3);
        expectText("a",WeightedSelector.select(weights,0));
        expectText("b",WeightedSelector.select(weights,1));
        expectText("b",WeightedSelector.select(weights,3));
        expectText("a",WeightedSelector.select(weights,4));
        java.util.Map<String,Integer> largeWeights=new java.util.LinkedHashMap<>();largeWeights.put("a",Integer.MAX_VALUE);largeWeights.put("b",Integer.MAX_VALUE);
        expectText("b",WeightedSelector.select(largeWeights,(long)Integer.MAX_VALUE));
        expectBoolean(true,ScheduleRules.withinCatchUpWindow(0,30));
        expectBoolean(true,ScheduleRules.withinCatchUpWindow(30,30));
        expectBoolean(false,ScheduleRules.withinCatchUpWindow(-1,30));
        expectBoolean(false,ScheduleRules.withinCatchUpWindow(31,30));
        expectBoolean(false,ScheduleRules.withinCatchUpWindow(1,-5));
        expectText("START",AdminCommandAction.parse(false,"start").name());
        expectText("START",AdminCommandAction.parse(true,"baslat").name());
        expectText("UNKNOWN",AdminCommandAction.parse(true,"start").name());
        expectText("CATEGORY_START",AdminCommandAction.parse(false,"category-start").name());
        expectText("CATEGORY_START",AdminCommandAction.parse(true,"kategori-baslat").name());
        expectText("AUTO",CommandLanguageMode.parse(null).name());
        expectText("TR",CommandLanguageMode.parse("turkish").name());
        expectText("EN",CommandLanguageMode.parse("EN").name());
        expectBoolean(true,CommandLanguageMode.AUTO.turkish(true,"tr","delivery"));
        expectBoolean(false,CommandLanguageMode.AUTO.turkish(true,"en","teslimat"));
        expectBoolean(true,CommandLanguageMode.TR.turkish(true,"en","delivery"));
        expectBoolean(false,CommandLanguageMode.EN.turkish(true,"tr","teslimat"));
        expectText("TR",CommandLanguageMode.AUTO.next().name());
    }

    private static void expect(DeliveryStartRules.Problem expected, DeliveryStartRules.Problem actual) {
        if (expected != actual) throw new AssertionError("Expected " + expected + " but got " + actual);
    }

    private static void expectText(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected '" + expected + "' but got '" + actual + "'");
    }

    private static void expectBoolean(boolean expected,boolean actual){if(expected!=actual)throw new AssertionError("Expected "+expected+" but got "+actual);}
}
