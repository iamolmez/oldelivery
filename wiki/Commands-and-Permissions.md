# Commands and Permissions

## Commands

| Command | Purpose |
|---|---|
| `/delivery` | Open the English player delivery menu |
| `/delivery town` | Open English Town contracts |
| `/delivery admin` | Open English administration |
| `/delivery reload` | Reload every GUI YAML file |
| `/delivery start <id>` | Start an enabled delivery |
| `/delivery stop <id>` | Stop an active delivery without granting completion rewards |
| `/delivery enable <id>` | Enable a delivery |
| `/delivery disable <id>` | Disable and safely stop a delivery |
| `/delivery status <id>` | Show enabled, active, type, and period state |
| `/delivery list [all\|active\|enabled\|disabled]` | List deliveries with an optional filter |
| `/delivery category-start <id>` | Run a category's weighted selection |
| `/delivery category-list` | List category IDs |
| `/teslimat` | Open the Turkish player delivery menu |
| `/teslimat kasaba` | Open Turkish Town contracts |
| `/teslimat yonetim` | Open Turkish administration |
| `/teslimat yenile` | Reload every GUI YAML file |
| `/teslimat baslat <id>` | Etkin bir teslimati baslatir |
| `/teslimat durdur <id>` | Aktif teslimati odul dagitmadan durdurur |
| `/teslimat ac <id>` | Teslimati etkinlestirir |
| `/teslimat kapat <id>` | Teslimati kapatir ve guvenle durdurur |
| `/teslimat durum <id>` | Etkinlik, aktiflik, tur ve donem bilgisini gosterir |
| `/teslimat liste [tumu\|aktif\|acik\|kapali]` | Teslimatlari istege bagli filtreyle listeler |
| `/teslimat kategori-baslat <id>` | Kategorinin agirlikli secimini calistirir |
| `/teslimat kategori-liste` | Kategori ID'lerini listeler |

Player menu commands are player-only, while management commands also support the server console. Command vocabulary is controlled independently with `command-language: AUTO`, `TR`, or `EN`. `AUTO` follows the detected player language; `TR` forces `/teslimat` and Turkish subcommands, while `EN` forces `/delivery` and English subcommands. The same option is available in **Administration → Global Settings → Command Language**.

## TAB completion

- In `AUTO`, English clients see `town`, while Turkish clients see `kasaba`.
- In `EN` or `TR`, every player sees only the selected command vocabulary.
- Administrators additionally see the matching management commands and delivery/category IDs.
- Administration suggestions are hidden from players without permission.

Creation, deletion, reward execution, and raw console-command editing remain GUI-only to reduce destructive mistakes.

## Permission

| Permission | Default | Purpose |
|---|---|---|
| `oldelivery.admin` | OP | Access administration and task management |

Town contract acceptance is controlled by Town mayor status rather than the administrator permission.
