package com.oldelivery;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class DurationMessageMigration {
    private static final Pattern LEGACY_UNIT = Pattern.compile(
            "(?i)%minutes%\\s*(?:(&[0-9a-fk-or])\\s*)?(?:dakika(?:dir|dır)?|dk|minutes?)\\b");

    private DurationMessageMigration() { }

    static String migrate(String value) {
        if (value == null || !value.contains("%minutes%")) return value;
        Matcher matcher = LEGACY_UNIT.matcher(value);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String color = matcher.group(1);
            matcher.appendReplacement(result, Matcher.quoteReplacement("%minutes%" + (color == null ? "" : " " + color)));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
