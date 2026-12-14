package com.oldelivery;

final class ScheduleRules {
    private ScheduleRules() { }
    static boolean withinCatchUpWindow(long minutesLate, int catchUpMinutes) {
        return minutesLate >= 0 && minutesLate <= Math.max(0, Math.min(1440, catchUpMinutes));
    }
}
