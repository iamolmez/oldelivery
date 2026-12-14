# Towny Integration

Towny is optional and is detected at runtime. Enable `towny-deliveries` from the Features menu to use Town contracts.

## Contract flow

1. A Town-type delivery becomes active.
2. The mayor opens `/delivery town` or `/teslimat kasaba`.
3. The mayor accepts the contract for the Town.
4. Online members of that Town receive a localized notification.
5. Members contribute requested resources.
6. Progress and contributors are stored separately for that Town.
7. Completion rewards eligible contributors and can reward the Town bank.

Only the mayor can accept the contract. Normal Town members may contribute after acceptance.

## Town systems

- Independent contracts and progress
- Town contribution leaderboard
- Delivery XP and Town levels
- Configurable bank reward
- First-Town competition bonus
- Population-based dynamic targets

## Default Town values

| Setting | Default |
|---|---:|
| Bank reward | 1000.0 |
| XP per completion | 100 |
| XP per level | 500 |
| First-completion bonus | 500.0 |
| Mayor-only contracts | Enabled |

Open General Settings, Features, then right-click Towny deliveries to access its detailed settings.

## Troubleshooting

If Town menus are unavailable, confirm that Towny is enabled, the feature toggle is on, and the player belongs to a Town. A mayor must accept the active contract before contributions begin.
