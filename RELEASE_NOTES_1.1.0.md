# OlDelivery 1.1.0

OlDelivery 1.1.0 focuses on flexible task creation, contribution progression, and a cleaner administration workflow.

## Added

- Empty-hand task creation. Administrators can create a blank delivery and configure its requirements afterward.
- A dedicated drag-and-drop requirement manager.
- Support for adding multiple different requirement items from the player inventory.
- Left-click amount editing, right-click contribution-point editing, and Q-key requirement removal.
- Per-requirement contribution points, allowing every delivered material to award a different number of points.
- Daily, weekly, and monthly contribution point tracking.
- Configurable daily, weekly, and monthly point thresholds and reward commands.
- Independent GUI toggles for daily, weekly, and monthly contribution rewards.
- `%player%` and `%points%` placeholders for periodic contribution reward commands.
- A dedicated task-period preset menu with Daily, Weekly, Monthly, and Custom options.
- Human-readable localized durations throughout menus, notifications, BossBars, and announcements.
- Flexible duration input such as `1.3 hours`, `1.5 days`, `3 days`, `1 week`, `27 days`, and `1 month`, including Turkish equivalents.
- Delivery-specific seasons with Daily, Weekly, Monthly, Custom, and Unlimited duration options.
- Optional automatic season renewal.
- Unlimited-item delivery competitions with a leaderboard isolated to each delivery.
- Delivery-specific first, second, and third place reward commands.
- Separate Season Management and Competition Management interfaces.
- Requirement sample items are safely returned to the administrator while their saved requirement icons remain available after reopening the editor.
- Weighted delivery categories with weekly and monthly scheduling.
- A future-month calendar that assigns a category or exact delivery to each date and time.
- Comprehensive live PlaceholderAPI values for deliveries, competitions, rankings, categories, and calendar assignments.
- A separate player-history visibility toggle that does not erase recorded history.
- A generated `gui/gui.yml` for global GUI styling and detailed category/calendar interface customization.

## Changed

- New deliveries now default to the Daily period preset.
- Daily, Weekly, and Monthly presets automatically apply suitable durations.
- Raw minute values are no longer shown to players for long task durations.
- Contribution leaderboards now use configured contribution points instead of raw delivered item counts.
- The task editor and documentation were updated for the new requirement and period workflows.
- Configuration version was increased to 5 and new defaults are merged automatically.

## Fixed

- Deliveries with no requirements can no longer announce a start and then disappear from the player menu.
- Removing the final requirement from an active delivery now safely stops that delivery.
- Town delivery start notifications now point eligible Town members to the dedicated Town delivery menu.
- Existing language files containing legacy strings such as `%minutes% minutes` or `%minutes% dakika` are migrated automatically, preventing output such as `1 day minutes`.

## Compatibility

- Paper 1.21–1.21.11
- Java 21
- Optional integrations: Towny, Vault, PlaceholderAPI

## Upgrade notes

- Back up the existing `plugins/OlDelivery` directory before updating.
- Replace the previous JAR with `OlDelivery-1.1.0.jar` and restart the server.
- Existing requirements remain compatible and default to one contribution point per delivered item when no custom value is configured.
- Existing custom durations continue to work.
