# Faction Top

Use the rankings to see which faction has the highest measured value. Leaders can inspect a faction's entry to see the configured breakdown and how its position compares with other factions.

| Command | What it does |
| --- | --- |
| `/f top` | Show the leaderboard ordered by current value. Hover over an entry to read its configured breakdown. |
| `/f top menu` | Open the interactive board and cycle through the configured categories. |
| `/f top history [tag]` | Show completed scans for your faction or another faction. |
| `/f top compare <tag>` | Compare your faction with an opponent. Use `/f top compare Ember Sky` to choose both. |
| `/f ptop` | Show the leaderboard ordered by potential value. |
| `/f top update` | Request a fresh calculation as an operator or bypassing administrator. |

![Ember’s Faction Top tooltip breaks down $300,000 in current value by spawner type.](../assets/showcase/top.png)

Set `factiontop-settings.enabled` to false in `factions.yml` to stop ranking commands, scans and gateway standings. Re-enable it and run a new scan before awarding prizes.

The bundled rules count owned chunks inside the base region. Set block and spawner values under `factiontop-settings` in `factions.yml`. The bundled ranking shows ten entries per page. The scan submits up to 30 chunks per batch every five ticks and caps outstanding loads at the same number. The update interval below is 30 minutes.

```yaml
# factions.yml
factiontop-settings:
  entries: 10
  chunks-per-tick: 30
  update-interval: 1800000
```

## Historical standings

Select **Faction Top** in `/f menu`. Click a team to see its scan history, newest first. The board opens on the first configured category. The gold number is the position in the displayed list, including a two-team comparison. The lore shows the faction's overall rank by measured value. Positive movement means the faction climbed since the previous complete round. A missing measurement appears as a dash or **No measurement**.

History uses measured values from complete rounds. Chat can change between scans as spawners mature. After a restart or reload, saved rows remain historical until a successful update. The board is a snapshot. Reopen it after a scan to see the latest results. All views require `factions.top`.

Each scan starts with a fixed list of factions. A faction created during a scan joins the next round. Other factions keep their results, and a faction that disbands during the scan drops out of the standings.

If the clock moves backward, Atlas skips history updates until the scan time is newer than each participating faction's latest sample. The first accepted scan starts a new leadership interval. Previously earned time stays on the board.

| Category | How to read it |
| --- | --- |
| `value` | Last measured value in a complete round. Ties use faction ID. |
| `hour`, `day` | Signed change since the last sample at or before the one-hour or 24-hour mark. The baseline must fall within the configured gap. |
| `peak` | Highest recorded score, including samples that have rolled out of the displayed list. |
| `lead` | Total time as the sole positive leader between consecutive successful scans. A tie, failed round, clock reversal, restart, settings reload or long gap breaks continuity. |

Configure `factiontop-settings.history` in `factions.yml`. The defaults keep 96 samples per faction (range 2 to 720), with `max-gap-seconds: 2700` (range 1 to 86400). Set `categories` to a nonempty ordered list of distinct category names. A shorter history may leave too few samples to calculate daily growth. Keep `open-menu: false` for chat on `/f top`. With it enabled, use `/f top 1` for chat.

Set `payout-at` to a Unix timestamp in **milliseconds** to display a countdown. Zero hides it. The timer shows **Due** after the deadline. Staff still verify scores and handle payments. No prize is issued automatically. See [feature toggles](../feature-toggles.md#raids-and-competition) and [AtlasGateway](../gateway.md#http-api).

## Which scores are verified?

A scan publishes a result only when every selected chunk succeeds and the set of eligible chunks still matches at completion. Missing worlds, failed chunk reads and changes in territory trigger one fresh attempt. The console reports successful, missing and failed counts if that attempt also fails.

| Situation | What players see |
| --- | --- |
| Complete scan, including an empty base | A measured score, which can legitimately be zero |
| Incomplete scan with a prior measurement | The previous measured total and its age. Potential value remains an estimate. |
| No complete scan on record | Unranked until the first successful scan |

Ties use the faction ID in lexical order. The change shown in the tooltip compares current value with the last complete scan. Live spawner maturation can change the current figure between scans.

Only changes in current value trigger takeover announcements. A change in potential value alone is silent. Announcements require two verified standings and a positive lead over the displaced faction. A rename, a tie or a removed faction alone produces no announcement.

## Earning Summit

With [achievements](faction-progression.md#achievements) enabled, the bundled **Summit** tier requires 60 continuous minutes as the sole verified leader with a positive current score. With scans 30 minutes apart, the first scan starts the clock, the second records 30 minutes and the third reaches 60. A tie breaks the run even when the leaderboard displays one faction first.

An incomplete scan, a new leader, a reload, a restart or a gap over `progression.achievements.top-max-gap-seconds` also starts the clock over. The best recorded duration survives. The default gap is 2,700 seconds. Allow time for the update interval and the scan itself.

## Before awarding prizes

Run `/f top update` and wait for the completion message. After a restart or successful configuration reload, prior scores remain provisional until a successful scan. If settings reload during the update, run it again before awarding prizes. Older files with no scan timestamp need a first full scan.

An unavailable stack count from an active spawner provider triggers the same retry as a failed chunk read. If the retry fails, check the server log and the provider before running the update again. Servers without a stacking provider still count one spawner per block.

With PlaceholderAPI, `%factionsuuid_faction_value_verified%` returns `true` for an online member whose faction has a verified measurement. Require a successful update and verified results before using the standings for awards. Atlas stores [payout contact information](faction-payout-contact.md). Staff or external plugins handle actual payouts.
