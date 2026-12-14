# Categories and Monthly Calendar

## Weighted categories

Open **Administration → Category Management**. A category contains delivery IDs and positive weights. When started, OlDelivery filters out disabled, active, missing, or invalid deliveries and selects one eligible delivery using the configured weights.

For example, weights `10`, `30`, and `60` produce approximate selection chances of 10%, 30%, and 60% among those eligible entries.

From the category editor you can:

- Toggle the category
- Add or remove deliveries
- Change each delivery weight
- Preview the current eligible selection probability
- Prevent the last selected delivery from repeating when an alternative is eligible
- Start a weighted selection immediately
- Select Weekly or Monthly scheduling
- Configure one or more real-world start times
- Configure weekdays or days of the month

Selecting **Add Delivery** opens a paginated GUI containing every configured delivery and its saved icon. Left-click adds a delivery with weight `1`, right-click adds it and asks for a weight, and Q removes it. Disabled deliveries are visibly marked and remain ineligible until enabled.

Right-click a category in the category list to start it. Press Q over a category to delete it.

## Monthly assignment calendar

Open **Administration → Monthly Delivery Calendar**. Navigate backward or forward without a fixed month limit.

- Left-click a date to assign a delivery or category.
- Right-click an assigned date to change its start time.
- Press Q over a date to clear it.
- Use **Copy to Next Month** to copy all assignments without overwriting occupied dates.
- A category assignment performs its weighted selection when the date and time arrive.
- A delivery assignment starts that exact delivery.
- Missing targets and duplicate automatic schedules are shown as warnings. Conflicting assignments are skipped instead of starting twice.
- If the server starts shortly after a scheduled time, the assignment is recovered within `scheduler.catch-up-minutes` (30 minutes by default).

Assignments use the plugin timezone and persist in `config.yml` under `monthly-calendar.assignments`.

## Player history visibility

Administration → General Settings → Features contains **Player History Menu**. Turning it off hides history from normal players while administrators retain access and history recording remains controlled separately by the main History feature.
