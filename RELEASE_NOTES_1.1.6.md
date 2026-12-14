# OlDelivery 1.1.6

## Added

- Added an independent `AUTO`, `TR`, or `EN` command-language setting, configurable from both `config.yml` and the administration GUI.
- Active deliveries now appear once with their configured delivery icon and localized name.
- Clicking a delivery opens a dedicated, paginated multi-requirement screen where players can inspect and submit each requested product.
- Added localized administrator commands for starting, stopping, enabling, disabling, inspecting, and listing deliveries, plus weighted category starts and category lists.
- Added live category, probability, scheduler, calendar-conflict, delivery, season, and competition PlaceholderAPI values.
- Added a paginated category delivery picker with saved icons, selected state, enabled state, and current weights.
- Added separate generated YAML files for every menu, including bilingual names/lore, decoration, dynamic templates, and visual slot overrides.

## Fixed

- Fixed valid deliveries sometimes reporting “no requirements” when they were already active or disabled.
- Requirements are reconciled with the saved configuration before a delivery starts, preventing stale in-memory data from causing false validation errors.
- Requirement changes now invalidate dynamic target caches immediately.
- Clearing requirements also clears stored exact-item templates so removed requirements cannot leave stale metadata.

## Optimized and hardened

- Category and monthly-calendar scans run once per minute instead of once per second.
- Scheduled services are isolated so an unexpected runtime error cannot permanently stop repeating tasks.
- Category counts, weights, times, and calendar assignments have defensive limits.
- Weighted selection safely handles very large totals.
- Duplicate calendar/native schedules are skipped.
- SQLite uses WAL mode, normal synchronization, and a busy timeout.
- Backups use a separate SQLite connection.
- Plugin shutdown cancels tasks and unregisters PlaceholderAPI cleanly.

## Configuration

- Configuration version: 7
- GUI configuration version: 3
- New setting: `command-language: AUTO`
- Supported command-language values: `AUTO`, `TR`, `EN`

## Compatibility

- Paper 1.21–1.21.11
- Java 21
- Optional integrations: Towny, Vault, PlaceholderAPI

Back up the existing `plugins/OlDelivery` directory, replace the old JAR with `OlDelivery-1.1.6.jar`, and fully restart the server.
