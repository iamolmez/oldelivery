package com.oldelivery;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DurationText {
    private static final Pattern INPUT=Pattern.compile("^([0-9]+(?:[.,][0-9]+)?)\\s*([\\p{L}]+)?$");
    private DurationText(){}
    public static String format(long minutes,String language){boolean tr="tr".equalsIgnoreCase(language);double value;String one,many;if(minutes>=43200&&minutes%43200==0){value=minutes/43200d;one=tr?"ay":"month";many=tr?"ay":"months";}else if(minutes>=10080&&minutes%10080==0){value=minutes/10080d;one=tr?"hafta":"week";many=tr?"hafta":"weeks";}else if(minutes>=1440){value=minutes/1440d;one=tr?"gün":"day";many=tr?"gün":"days";}else if(minutes>=60){value=minutes/60d;one=tr?"saat":"hour";many=tr?"saat":"hours";}else{value=minutes;one=tr?"dakika":"minute";many=tr?"dakika":"minutes";}String number=Math.abs(value-Math.rint(value))<0.0001?Long.toString(Math.round(value)):String.format(Locale.US,"%.1f",value);return number+" "+(Math.abs(value-1d)<0.0001?one:many);}
    public static long parseMinutes(String input){String normalized=Normalizer.normalize(input.trim().toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}+","");Matcher m=INPUT.matcher(normalized);if(!m.matches())throw new IllegalArgumentException();double value=Double.parseDouble(m.group(1).replace(',','.'));String unit=m.group(2)==null?"m":m.group(2);double factor=switch(unit){case "m","min","mins","minute","minutes","dk","dakika"->1;case "h","hr","hrs","hour","hours","saat"->60;case "d","day","days","gun"->1440;case "w","week","weeks","hafta"->10080;case "mo","month","months","ay"->43200;default->throw new IllegalArgumentException();};return Math.max(1,Math.round(value*factor));}
}
