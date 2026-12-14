package com.oldelivery;

enum CommandLanguageMode {
    AUTO, TR, EN;

    static CommandLanguageMode parse(String raw) {
        if (raw == null) return AUTO;
        return switch (raw.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "TR", "TURKISH" -> TR;
            case "EN", "ENGLISH" -> EN;
            default -> AUTO;
        };
    }

    boolean turkish(boolean player, String playerLanguage, String label) {
        if (this == TR) return true;
        if (this == EN) return false;
        return player ? "tr".equalsIgnoreCase(playerLanguage) : "teslimat".equalsIgnoreCase(label);
    }

    CommandLanguageMode next() {
        return this == AUTO ? TR : this == TR ? EN : AUTO;
    }
}
