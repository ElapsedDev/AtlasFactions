# Alerts and rally points

Open **Defense dashboard** in `/f menu` or run `/f defense`. The panel shows the [wall and buffer clocks](defense-checks.md), shield status, active raid timers, rally point and latest alert. Select an area to **confirm a check**. Select the book for check history or the gold ingot for rankings. A button appears only when its destination is available to you.

## Commands and access

Use `/f help 10` in the default help book for a quick reference. All nine commands require faction membership. The player permission kit includes the nodes below. The minimum roles are configurable. A higher role can also use a command. Alerts and navigation recheck access at delivery, including territory and permanent faction restrictions on `/f alerts` and `/f rally`.

| Command | Bukkit permission | Minimum role | Purpose |
| --- | --- | --- | --- |
| `/f defense` | `factions.defense` | Recruit | Open the defense dashboard. |
| `/f alert <message>` | `factions.alert` | Moderator | Send a plain-text alert or a preset such as `/f alert #walls`. |
| `/f panic` | `factions.panic` | Member | Ask for help and share your current world and block coordinates. |
| `/f alerts` | `factions.alerts` | Recruit | Receive alerts and review recent alerts, newest first. |
| `/f alerts settings` | `factions.alerts.settings` | Recruit | Choose which notifications and navigation aids you receive. |
| `/f rally` | `factions.rally` | Recruit | See the rally point and receive location updates. |
| `/f rally set` | `factions.rally.set` | Moderator | Set or replace the rally point at your feet. |
| `/f rally clear` | `factions.rally.clear` | Moderator | Remove the rally point. |
| `/f ping` | `factions.ping` | Member | Mark your current position briefly. |

## Calling for help

Use `/f alert #walls`, `/f alert #buffers` or `/f alert #defend` for the bundled messages. Custom alerts accept up to 120 characters by default. Formatting codes, markup and control characters are rejected. A rejected message does not start a cooldown.

Alerts go to eligible online members. The confirmation means the server accepted the request. Every recipient may still have delivery muted or blocked. The history records the sender, time and message. A panic entry records who asked for help and when. Its automatic coordinates appear only in the live message. Anything you type into a regular alert, including coordinates, can be read later by members with history access.

![Rowan’s alert asks the team to meet at the cannon on the west wall.](../assets/gameplay/coordination.png)

Under **Notification settings**, mute regular alerts, emergencies or location chat independently. You can also turn off titles, sounds or the navigation bar. Muting delivery leaves the history available. Preferences follow your player account.

## Finding a rally point

A rally lasts five minutes by default. A ping takes priority for 15 seconds. When the ping expires, navigation resumes toward any remaining rally. Clearing a rally leaves the ping alone. Panic alerts leave both markers alone.

The action bar updates every second. It shows the compass bearing, straight-line distance in blocks and remaining time. In another world you see the destination world instead. Click a location message to put its three coordinates into the chat input. You choose whether to send them. These commands never teleport you.

On Bukkit and Paper, if the owner enables compass tracking, turn it on in `/f alerts settings`. The compass points to a marker only in its world. When tracking ends, the plugin restores your previous compass target if another plugin has not changed it. Folia uses the action bar and chat for navigation. It leaves compass targets alone because a player’s region may stop ticking before the plugin can restore the target.

## Server settings

Edit `coordination` in `factions.yml`, then run `/f reload`. Reopen menus after reloading.

| Key under `coordination` | Behavior |
| --- | --- |
| `enabled`, `include-alts` | Enable the suite and allow alt accounts respectively. Alts are excluded by default. |
| `commands.<name>.enabled`, `commands.<name>.role` | Set access per command. Use `alerts-settings`, `rally-set` and `rally-clear` for the nested commands. Roles are `recruit`, `normal`, `moderator`, `coleader` and `leader`. |
| `commands.<name>.cooldown-seconds` | Per sender, faction and action. Defaults are 15 for alert and rally-set, 60 for panic and 10 for ping. Zero disables a cooldown. Maximum 86400. |
| `custom-messages`, `max-length`, `presets` | Allow typed messages, set their limit from 1 to 256 and define named messages. Use lowercase letters, digits, hyphens or underscores for preset keys. Set `presets: {}` for none. Preset text may contain up to 256 characters. |
| `history-limit` | Show up to 50 entries by default, configurable from 1 to 500. The next alert trims stored history to the selected size. |
| `raid-start-alerts` | Off by default. Record and send an alert to the defending faction when a hit opens a raid. Timer refreshes do not repeat it. |
| `titles`, `alert-sound`, `panic-sound` | Show titles and optionally play server-version sound identifiers. Empty sound names are silent. |
| `rally-seconds`, `ping-seconds` | Lifetimes in seconds, from 1 to 86400. Changes apply to new markers. |
| `clickable-coordinates`, `action-bar`, `compass` | Allow coordinate suggestions, live guidance and optional compass tracking. Compass tracking defaults to off. |

Disabling `commands.alerts` also stops new regular, panic and automatic raid alerts. Disabling `commands.rally` also disables setting, clearing, pinging and navigation. The defense and preference menus have separate switches. Existing [check commands](defense-checks.md) work independently.

Edit `dashboard.shortcuts.defense`, `dashboard.defense` and `dashboard.alert-settings` in `menus.yml` to move or hide buttons and change their icons, titles and lore. Slots start at zero. Use `enabled: false` to hide a button. The history uses `dashboard.stats` for labels, pagination, entry layout and the empty state. Times use `member-stats.time-zone`. Edit the corresponding command entries in `messages.yml` for chat, title and navigation text.
