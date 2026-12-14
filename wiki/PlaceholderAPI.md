# PlaceholderAPI

Install PlaceholderAPI and enable the `placeholderapi` feature. OlDelivery registers its expansion automatically. Values update whenever the consuming scoreboard, hologram, TAB list, or chat plugin requests them.

## Global player placeholders

| Placeholder | Value |
|---|---|
| `%oldelivery_contribution%` | Player's lifetime contribution points |
| `%oldelivery_weekly_streak%` | Player's current weekly streak |
| `%oldelivery_history_count%` | Stored delivery history entry count |
| `%oldelivery_active_count%` | Active deliveries relevant to the player |
| `%oldelivery_active_id%` | First relevant active delivery ID |
| `%oldelivery_remaining_minutes%` | Legacy remaining-minute value for the first active delivery; `-1` means unlimited |
| `%oldelivery_progress_percent%` | Legacy progress percentage for the first active delivery |

The first relevant active delivery also supports:

```text
%oldelivery_active_name%
%oldelivery_active_type%
%oldelivery_active_season%
%oldelivery_active_period%
%oldelivery_active_competition%
%oldelivery_active_remaining%
%oldelivery_active_remaining_minutes%
%oldelivery_active_participants%
%oldelivery_active_total_points%
%oldelivery_active_total_items%
%oldelivery_active_player_points%
%oldelivery_active_player_rank%
%oldelivery_active_requirements_count%
%oldelivery_active_progress_percent%
%oldelivery_active_started_at%
%oldelivery_active_ends_at%
```

## Delivery and live competition placeholders

Replace `<id>` with the full delivery ID. IDs containing underscores are supported. Both `delivery_` and `competition_` prefixes accept the same live metrics.

```text
%oldelivery_delivery_<id>_active%
%oldelivery_delivery_<id>_enabled%
%oldelivery_delivery_<id>_name%
%oldelivery_delivery_<id>_type%
%oldelivery_delivery_<id>_season%
%oldelivery_delivery_<id>_period%
%oldelivery_delivery_<id>_competition%
%oldelivery_delivery_<id>_remaining%
%oldelivery_delivery_<id>_remaining_minutes%
%oldelivery_delivery_<id>_participants%
%oldelivery_delivery_<id>_total_points%
%oldelivery_delivery_<id>_total_items%
%oldelivery_delivery_<id>_player_points%
%oldelivery_delivery_<id>_player_rank%
%oldelivery_delivery_<id>_requirements_count%
%oldelivery_delivery_<id>_progress_percent%
%oldelivery_delivery_<id>_started_at%
%oldelivery_delivery_<id>_ends_at%
```

For example:

```text
%oldelivery_competition_weekly_diamonds_player_points%
%oldelivery_competition_weekly_diamonds_player_rank%
%oldelivery_competition_weekly_diamonds_total_items%
```

Live placement placeholders are available for every positive rank:

```text
%oldelivery_competition_<id>_top_1_name%
%oldelivery_competition_<id>_top_1_uuid%
%oldelivery_competition_<id>_top_1_points%
```

Change `1` to `2`, `3`, `10`, or another rank.

## Category placeholders

```text
%oldelivery_category_<id>_enabled%
%oldelivery_category_<id>_entry_count%
%oldelivery_category_<id>_eligible_count%
%oldelivery_category_<id>_last_selected%
%oldelivery_category_<id>_last_executed%
%oldelivery_category_<id>_repeat_protection%
%oldelivery_category_<id>_chance_<delivery>%
%oldelivery_category_<id>_schedule_mode%
%oldelivery_category_<id>_times%
%oldelivery_category_<id>_weekdays%
%oldelivery_category_<id>_month_days%
```

## Monthly calendar placeholders

```text
%oldelivery_calendar_today_date%
%oldelivery_calendar_today_type%
%oldelivery_calendar_today_id%
%oldelivery_calendar_today_time%
%oldelivery_calendar_today_conflict%
%oldelivery_calendar_next_date%
%oldelivery_calendar_next_type%
%oldelivery_calendar_next_id%
%oldelivery_calendar_next_time%
%oldelivery_calendar_next_conflict%
%oldelivery_scheduler_catch_up_minutes%
```

## Troubleshooting

If a placeholder is not replaced, verify that PlaceholderAPI loaded before OlDelivery, the `placeholderapi` feature is enabled, and the consuming plugin supports PlaceholderAPI. Empty output means the requested delivery, category, rank, or calendar assignment does not exist.
