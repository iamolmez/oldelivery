<p align="center">
  <img src="media-kit/modrinth/01-oldelivery-hero.png" alt="OlDelivery — real-time delivery quests" width="100%">
</p>

<h1 align="center">OlDelivery</h1>

<p align="center">
  Real-time personal, shared, and Town delivery quests for Paper servers.
</p>

<p align="center">
  <img alt="Paper" src="https://img.shields.io/badge/Paper-1.21--1.21.11-2C2F33?style=flat-square">
  <img alt="Java" src="https://img.shields.io/badge/Java-21-E76F00?style=flat-square">
  <img alt="Version" src="https://img.shields.io/badge/version-1.1.6-16A36A?style=flat-square">
  <img alt="Languages" src="https://img.shields.io/badge/languages-TR%20%7C%20EN-F4B942?style=flat-square">
</p>

OlDelivery turns resource collection into scheduled server events. Create personal objectives, server-wide deliveries, or independent Town contracts with fully in-game administration, flexible rewards, automatic Turkish/English localization, and persistent SQLite storage.

## Highlights

- Personal, shared, and Town delivery modes
- Real-world scheduling with configurable timezone and weekdays
- Category-based in-game task editor
- Automatic Turkish and English client-language detection
- Localized commands, menus, messages, and TAB suggestions, with independent `AUTO`, `TR`, or `EN` command-language selection
- Mayor-approved Town contracts with per-Town progress
- Item, XP, command, random-item, and optional Vault money rewards
- Contribution bonuses, weekly streaks, emergency events, and leaderboards
- Weighted delivery categories with weekly or monthly automatic selection
- A future-month assignment calendar for exact deliveries or categories
- Live competition, category, and calendar PlaceholderAPI values
- Separate DeluxeMenus-style visual YAML files for every GUI under `plugins/OlDelivery/gui/menus/`, with bilingual names/lore and protected OlDelivery actions
- Per-requirement contribution points with daily, weekly, and monthly reward targets
- Login and Town-member notifications
- Optional Towny, Vault, and PlaceholderAPI integrations
- SQLite persistence, automatic backups, legacy migration, and reward protection
- Configurable BossBar, ActionBar, sounds, and particles

## Delivery modes

### Personal

Every player has separate progress and completes the task independently. Personal deliveries are ideal for daily objectives and individual progression.

### Shared

All players contribute toward one server-wide target. Individual contributions are recorded and can be used to calculate bonus rewards.

### Town

Every Town receives an independent contract, progress state, contributor list, and completion result. The Town mayor must accept an active contract before members can contribute.

When a contract is accepted, only online members of that Town receive the notification.

## Real-world scheduling

Deliveries use the real clock rather than Minecraft time. Every task can define:

- One or more start times
- Active weekdays
- Event duration
- Server timezone
- Pre-event announcement times
- Manual starts
- Reward-free test starts

For example, a task can start every Friday, Saturday, and Sunday at `18:00`, remain active for 60 minutes, and announce itself 10, 5, and 1 minute before it begins.

## In-game administration

Open the administration interface with:

```text
/delivery admin
```

Turkish clients can use:

```text
/teslimat yonetim
```

The task editor is separated into clear categories:

- General information
- Schedule and calendar
- Requirements
- Rewards
- Town settings
- Advanced settings

Administrators can configure task type, localized names and descriptions, icons, requested materials, exact custom items, start times, duration, active weekdays, dynamic targets, rewards, templates, and test mode without manually editing configuration files.

The player menu displays every active delivery once using its configured delivery icon and localized delivery name. Clicking the icon opens that delivery's requirement screen; players can inspect every requested item and click each one to deliver matching inventory items.

New tasks may be created with an empty hand. Open the Requirements category and drag multiple items from the player inventory into the manager. Left-click a requirement to change its amount, right-click to change points per item, or press Q over it to remove it.

## Item requirements

Tasks can request normal materials or exact custom items. Exact requirements can preserve:

- Custom display name
- Item lore
- CustomModelData
- Other item metadata used for similarity checks

The required amount may be fixed or dynamically scaled according to online player count or Town population.

The Schedule category contains period presets for daily, weekly, monthly, custom, and unlimited tasks. **Season Management** controls season numbering, duration, automatic renewal, and manual season completion. **Competition Management** separately controls unlimited collection, the delivery leaderboard, and placement rewards.

A delivery can also run as an unlimited-item competition. Players may deliver the configured materials throughout the entire season without completing the task early. Its contribution leaderboard is isolated from every other delivery. Administrators can configure any number of console reward commands for first, second, and third place; supported placeholders are `%player%`, `%rank%`, `%points%`, and `%delivery%`.

## Rewards

Each task can use any combination of:

- Experience
- Item rewards
- Console commands
- Vault economy money
- Random reward-pool items
- Contribution-based bonus experience
- Weekly streak bonuses
- Town bank rewards
- First-completion Town bonuses
- Delivery-specific season placement rewards

Persistent one-time reward identifiers prevent the same reward from being claimed repeatedly for one task cycle. Inventory overflow is safely dropped at the player's location.

## Automatic localization

OlDelivery detects each player's Minecraft client locale.

| Client language | Player menu | Town contracts | Administration |
|---|---|---|---|
| English | `/delivery` | `/delivery town` | `/delivery admin` |
| Turkish | `/teslimat` | `/teslimat kasaba` | `/teslimat yonetim` |

Players see menus, notifications, task names, descriptions, and TAB suggestions in their own language. Commands belonging to the other language are hidden from normal TAB completion.

Language files are stored under:

```text
plugins/OlDelivery/lang/messages_en.yml
plugins/OlDelivery/lang/messages_tr.yml
```

## Towny integration

When Towny support is enabled, OlDelivery provides:

- Mayor-approved delivery contracts
- Independent task progress for every Town
- Per-Town contribution tracking
- Town delivery experience and levels
- Town bank rewards
- First-Town completion bonuses
- Permanent Town leaderboards
- Notifications limited to the relevant Town

Towny is optional. Personal and shared deliveries continue to work when it is not installed.

## Optional event systems

The administration GUI can enable or disable these systems separately:

- BossBar
- ActionBar
- Sounds and particles
- Player leaderboards
- Town leaderboards
- Delivery history
- Random rewards
- Contribution rewards
- Weekly streaks
- Emergency deliveries
- Vault economy support
- PlaceholderAPI support
- Towny deliveries
- Login notifications
- Town contract notifications

Emergency-event chance and duration, weekly bonus values, contribution multipliers, and Town settings can also be adjusted in-game.

## Notifications

When a player joins, OlDelivery can list active deliveries relevant to that player, including their type and remaining time.

When a mayor accepts a Town contract, the notification is sent only to online players belonging to the same Town. Login and Town contract notifications can be toggled independently.

## PlaceholderAPI

PlaceholderAPI includes global player values plus live delivery, season, competition ranking, category, and monthly calendar values. Common placeholders include:

```text
%oldelivery_contribution%
%oldelivery_weekly_streak%
%oldelivery_active_count%
%oldelivery_active_id%
%oldelivery_remaining_minutes%
%oldelivery_progress_percent%
%oldelivery_active_remaining%
%oldelivery_competition_<id>_player_points%
%oldelivery_competition_<id>_player_rank%
%oldelivery_competition_<id>_top_1_name%
%oldelivery_category_<id>_last_selected%
%oldelivery_category_<id>_eligible_count%
%oldelivery_category_<id>_repeat_protection%
%oldelivery_category_<id>_chance_<delivery>%
%oldelivery_calendar_today_id%
%oldelivery_calendar_today_conflict%
%oldelivery_calendar_next_date%
```

## Requirements

| Requirement | Version |
|---|---|
| Server | Paper 1.21–1.21.11 |
| Java | 21 |
| OlDelivery | 1.1.6 |

No plugin dependency is required for the core delivery system.

Optional integrations:

- Towny
- Vault with a compatible economy provider
- PlaceholderAPI

## Installation

1. Download or build `OlDelivery-1.1.6.jar`.
2. Place the JAR in the server's `plugins` directory.
3. Start or restart the Paper server using Java 21.
4. Open `/delivery admin` or `/teslimat yonetim`.
5. Create and configure deliveries from the in-game menus.
6. Install Towny, Vault, or PlaceholderAPI only for the integrations you want to use.

## Permissions

| Permission | Description | Default |
|---|---|---|
| `oldelivery.admin` | Access to OlDelivery administration | OP |

## Data storage and backups

OlDelivery stores active tasks, player progress, Town progress, contributions, pending rewards, and statistics in SQLite.

```text
plugins/OlDelivery/
├── config.yml
├── lang/
│   ├── messages_en.yml
│   └── messages_tr.yml
├── database/
│   ├── delivery.db
│   ├── legacy-data.yml
│   └── backups/
└── logs/
    └── audit.yml
```

The plugin includes:

- Automatic database backups
- Configurable backup interval
- Configurable backup retention count
- Legacy `data.yml` import
- Legacy folder migration
- Active-task recovery after restart
- Persistent pending rewards
- Persistent one-time reward protection

## Building from source

The project includes the Gradle Wrapper, so a separate Gradle installation is not required.

### Windows

```powershell
.\gradlew.bat clean build
```

### Linux and macOS

```bash
./gradlew clean build
```

The compiled plugin is created at:

```text
build/libs/OlDelivery-1.1.6.jar
```

## Gallery

<p align="center">
  <img src="media-kit/modrinth/02-town-delivery-background.png" alt="Players contributing resources to a Town delivery contract" width="100%">
</p>

Additional in-game screenshots will cover the player delivery menu, category-based task editor, schedule calendar, Town contract acceptance, reward manager, and Turkish/English localization.

## Author

Developed by **OlPlugins**.

Suggestions, bug reports, and usability feedback are welcome through the repository's issue tracker.
