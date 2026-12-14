# GUI Customization

OlDelivery generates a separate YAML file for every menu after the first server start:

```text
plugins/OlDelivery/gui/settings.yml
plugins/OlDelivery/gui/menus/admin-dashboard.yml
plugins/OlDelivery/gui/menus/delivery-list.yml
plugins/OlDelivery/gui/menus/town-delivery-list.yml
plugins/OlDelivery/gui/menus/admin-deliveries.yml
plugins/OlDelivery/gui/menus/delivery-editor.yml
plugins/OlDelivery/gui/menus/settings.yml
plugins/OlDelivery/gui/menus/features.yml
plugins/OlDelivery/gui/menus/creation.yml
plugins/OlDelivery/gui/menus/confirmation.yml
plugins/OlDelivery/gui/menus/weekly-calendar.yml
plugins/OlDelivery/gui/menus/templates.yml
plugins/OlDelivery/gui/menus/rewards.yml
plugins/OlDelivery/gui/menus/requirements.yml
plugins/OlDelivery/gui/menus/leaderboard.yml
plugins/OlDelivery/gui/menus/history.yml
plugins/OlDelivery/gui/menus/town-leaderboard.yml
plugins/OlDelivery/gui/menus/delivery-leaderboard.yml
plugins/OlDelivery/gui/menus/audit.yml
plugins/OlDelivery/gui/menus/town-settings.yml
plugins/OlDelivery/gui/menus/period-presets.yml
plugins/OlDelivery/gui/menus/contribution-rewards.yml
plugins/OlDelivery/gui/menus/season.yml
plugins/OlDelivery/gui/menus/competition.yml
plugins/OlDelivery/gui/menus/categories.yml
plugins/OlDelivery/gui/menus/category-editor.yml
plugins/OlDelivery/gui/menus/category-delivery-picker.yml
plugins/OlDelivery/gui/menus/monthly-calendar.yml
plugins/OlDelivery/gui/menus/calendar-picker.yml
```

The old `gui/gui.yml` is retained as a migration source. Existing title, size, slot, and material choices are copied into matching menu files without overwriting later administrator edits.

## Global appearance

`gui/settings.yml` controls default decoration:

```yaml
gui-version: 3
decoration:
  enabled: true
  background: BLACK_STAINED_GLASS_PANE
  toolbar: GRAY_STAINED_GLASS_PANE
```

Every menu may override `decoration.background` and `decoration.toolbar`, or disable automatic filling with `decoration.enabled: false`.

## Menu and fixed action items

```yaml
title: '&8Category Editor'
title-tr: '&8Kategori Duzenleyici'
title-en: '&8Category Editor'
size: 54

items:
  add-delivery:
    slot: 12
    material: CHEST
    amount: 1
    glow: false
    display-name-tr: '&aTeslimat Sec'
    display-name-en: '&aSelect Delivery'
    lore-tr:
      - '&7Butun teslimatlari acar.'
    lore-en:
      - '&7Opens every available delivery.'
```

Supported visual fields are `material`, `amount`, `glow`, `custom-model-data`, `unbreakable`, `item-flags`, `enchantments`, `display-name`, `display-name-tr`, `display-name-en`, `lore`, `lore-tr`, `lore-en`, and `clear-lore`. `%player%` inserts the viewer's name. `%original%` inserts the original item name or joined lore.

```yaml
custom-model-data: 1205
unbreakable: true
item-flags:
  - HIDE_ATTRIBUTES
  - HIDE_ENCHANTS
enchantments:
  'minecraft:unbreaking': 1
```

Invalid materials, sizes, amounts, and slots fall back safely. Size may expand to 54 but cannot shrink below the menu's required size.

## Dynamic and older menu items

Use `slot-overrides` to restyle an item already rendered at a slot:

```yaml
slot-overrides:
  '10':
    material: DIAMOND
    glow: true
    display-name-tr: '&bOzel Dugme'
    display-name-en: '&bCustom Button'
    lore:
      - '&7%original%'
```

This changes appearance, not the protected action. Move fixed controls through `items.<action>.slot`; `slot-overrides` intentionally does not move actions.

Dynamic lists may expose `templates`. `category-delivery-picker.yml`, for example, contains `templates.delivery` to style every delivery without losing its identity or click behavior.

## Security boundary

The appearance is DeluxeMenus-style configurable, but arbitrary YAML commands are intentionally unsupported. Actions remain mapped to validated OlDelivery operations, preventing malformed files from granting permissions, running console commands, duplicating items, or bypassing delivery checks.

Reload changes with `/teslimat yenile` for Turkish players or `/delivery reload` for English players. Only administrators can see and use the localized reload subcommand.
