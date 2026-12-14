# Features and Integrations

Open Administration, General Settings, then Features. Left-click toggles a feature. Some entries support right-click configuration.

## Feature toggles

- BossBar
- Player leaderboards
- Delivery history
- Random rewards
- Contribution rewards
- Weekly streaks
- Emergency deliveries
- Vault economy
- PlaceholderAPI
- Towny deliveries
- Sounds and particles
- ActionBar
- Login notifications
- Town contract notifications

## Detailed controls

- Right-click **Emergency Deliveries** to change chance per minute.
- Shift + right-click it to change duration.
- Right-click **Weekly Streaks** to change bonus XP per step.
- Right-click **Contribution Rewards** to change its multiplier.
- Right-click **Towny Deliveries** to open Town settings.

## Integration behavior

Vault, Towny, and PlaceholderAPI are soft dependencies. Missing integrations do not disable the core plugin.

Vault also needs an economy provider. PlaceholderAPI placeholders are registered only while its feature is enabled and PlaceholderAPI is present.

## Feedback configuration

Delivery/completion sounds and particles are stored under `feedback`. Use valid Bukkit sound and particle names when editing manually.
