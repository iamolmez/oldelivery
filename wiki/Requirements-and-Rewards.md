# Requirements and Rewards

Each active delivery appears once in the player menu with its configured delivery icon and localized name. Clicking it opens a dedicated requirement screen. Every requested product shows its own target and progress, and clicking that product delivers matching items from the player's inventory.

## Requirements

Hold an item and use the requirement action in the task editor. Enter the desired amount when prompted.

Drag different items from the player inventory into the requirement manager, or Shift-click them in the lower inventory, to build a multi-item list. The real sample stack is safely returned to the administrator's inventory; the saved requirement template remains visible whenever the manager is reopened. If the inventory has no room during a return, the item is dropped safely at the administrator's location.

Left-click a saved entry to change its amount, right-click to change contribution points per item, and press Q while hovering it to delete it.

OlDelivery can match normal materials or exact custom items. Exact item templates may preserve custom name, lore, CustomModelData, and other similarity metadata.

Dynamic targets can scale requirements according to online player count or Town population. Use this for goals that should remain balanced across different server sizes.

## Reward types

- Experience
- Items
- Console commands
- Vault economy money
- Random reward-pool items
- Contribution-based bonus XP
- Weekly streak bonus XP
- Town bank rewards
- First-completion Town bonus

Daily, weekly, and monthly contribution targets can each run a configurable console reward command. Use `%player%` and `%points%` in these commands. Configure them from General Settings → Contribution Point Rewards.

Use `%player%` inside reward commands where the receiving player name should be inserted.

## Reward safety

Rewards use persistent cycle-specific identifiers. This prevents repeated claims for the same task occurrence. Offline eligible players can receive pending rewards when they join, provided the configured delivery still exists.

If a player's inventory is full, item overflow is dropped naturally at the player's location.

## Test mode

Test mode exercises task progress without distributing rewards. Always use it after changing complex requirements or command rewards.

## Vault

Money rewards require Vault, a compatible economy provider, and the `vault-economy` feature. Core item, XP, and command rewards do not require Vault.
