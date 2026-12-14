# Scheduling

OlDelivery checks delivery expiry and BossBars every second. Category and monthly-calendar schedules are checked once per minute to avoid unnecessary per-second configuration scans.

`scheduler.catch-up-minutes` controls how long a missed category or calendar start remains eligible after a restart or temporary stall. The default is 30 minutes and the accepted safety range is 0–1440 minutes. Each executed slot is persisted so restarting the server cannot execute the same slot again.

`scheduler.error-log-cooldown-seconds` rate-limits repeated scheduler stack traces. An unexpected failure is isolated to that run; the repeating task remains active and tries again on its next interval.

OlDelivery uses real-world time in the timezone configured under `timezone`. The default is `Europe/Istanbul`.

## Open the schedule editor

1. Open administration.
2. Open Delivery Management.
3. Shift + left-click a task.
4. Select the **Schedule** category at the top.

## Start times

Add one or more times in 24-hour `HH:mm` format, for example:

```text
09:30
18:00
22:15
```

A task may start multiple times on an enabled day. Use the clear-times action to remove its schedule.

## Weekday calendar

Open **Delivery Calendar** from the Schedule category. Green days are active and gray days are inactive. Click a day to toggle it. When no explicit day list exists, all weekdays are treated as active.

## Duration

Use the duration controls for quick adjustments or enter a readable duration such as `3 days`, `1.5 weeks`, `27 days`, or `2 months` through chat input. Turkish equivalents are accepted for Turkish clients.

Open the dedicated task-period preset screen and select Daily, Weekly, Monthly, Custom, or Unlimited. Unlimited tasks remain active until an administrator ends or disables them.

## Seasons and automatic renewal

Open **Season Management** from the Schedule category.

- **Season System** enables season numbering for that delivery.
- **Automatic Renewal** starts a fresh season when a finite season ends.
- Daily, weekly, monthly, and custom seasons reset progress and the delivery-specific ranking when renewed.
- **End Current Season** finalizes the current ranking immediately. If automatic renewal applies, the next season starts afterward.

Automatic scheduled starts never reset a delivery that is already active.

## Unlimited-item competitions

Open the separate **Competition Management** screen from the Schedule category, then enable **Unlimited Delivery Competition** for a collection race such as accepting unlimited diamonds for one week. Configured requirements determine which materials are accepted, but their target amounts no longer end the delivery. Every accepted item awards that requirement's configured contribution points.

The leaderboard belongs only to that delivery and resets with its season. Players can Shift-click the delivery in the player menu to view it. From the season menu, configure any number of reward commands for first, second, and third place. Available placeholders are `%player%`, `%rank%`, `%points%`, and `%delivery%`.

Right-click a placement reward to clear all commands assigned to that place.

## Announcements

`announce-before-minutes` defines how early upcoming tasks are announced. The default values are 10, 5, and 1 minute.

## Timezone changes

Change the timezone from general settings. Use a valid Java timezone identifier such as `Europe/Istanbul`, `Europe/London`, or `America/New_York`.

After changing time-related settings, verify the next task using test mode.
