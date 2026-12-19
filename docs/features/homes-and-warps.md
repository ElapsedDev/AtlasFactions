# Homes and warps

Set one faction home for routine trips. Add named warps for places your team visits often, such as farms. Create warps inside your faction's claims.

| Command | What it does |
| --- | --- |
| `/f sethome`, `/f home` | Set the faction home or return to it. |
| `/f setwarp <name> [password]` | Save your position as a named warp with an optional password. |
| `/f warp`, `/f warp <name> [password]`, `/f delwarp <name>` | Open the warp menu, travel directly, or delete a destination. |
| `/f wild`, `/f stuck` | Look for a wilderness destination or request a delayed escape when stuck. |

![The farm warp tooltip shows that the password and travel fee are disabled.](../assets/gameplay/homes-and-warps.png)

For example, run `/f setwarp farm` in your claim, then use `/f warp farm` to return. When the list outgrows the slots in `menus.yml` under `warp-settings.warp-menu.slots`, use the first and last inventory slots to move between pages.

The [WARPS upgrade](faction-upgrades.md) and any active [warp perk](faction-progression.md#perks) set the limit. If a perk ends and you have more warps than the limit, you can still travel to them and delete them. Restore the bonus or delete enough warps to reach the limit before replacing a destination. Creating a new one requires a free slot.

## Password prompts

Select a protected warp in `/f warp` and wait for the password prompt before replying in chat. The default timeout is five seconds. Each retry starts a new timer, even for the same warp. If the prompt expires, reopen the menu before typing your password. A message sent after expiry goes through normal chat.

AtlasFactions consumes the reply for the selected destination. If another member deletes or replaces that warp, reopen the menu and select it again. Disconnecting or restarting the server ends the prompt.

## Warmups and fees

| Trip | Delay setting |
| --- | --- |
| AtlasFactions home | `faction-settings.warmups.f-home` in `factions.yml` |
| Direct warp or a warp after a password reply | `faction-settings.warmups.f-warp` in `factions.yml` |
| Unprotected menu warp | `warp-settings.warm-up` in `menus.yml` (defaults to zero) |

The travel perk reduces these AtlasFactions delays, down to zero at 100%. When EssentialsX handles `/f home`, EssentialsX controls its own delay and cooldown. The perk leaves those settings unchanged.

In `menus.yml`, set `warp-settings.password-timeout` in seconds. To charge for unprotected menu warps, enable `warp-settings.cost.enabled` and set `warp-settings.cost.activate`. Direct commands, password replies and admin bypass keep their existing fee exemptions.

Use whole amounts for the clearest price display. The bundled menu shows the integer part of the configured price even for exempt trips. A price of `20.75` appears as `20`, but a paid trip requests the full `20.75` from the economy provider.

AtlasFactions checks funds when the player selects a paid warp and withdraws the fee after the warmup, immediately before travel. An interrupted warmup or a changed destination costs nothing. A failed withdrawal stops the trip. If the teleport fails, AtlasFactions requests a refund. If the economy provider declines the refund, staff should check the logged player UUID and amount against the economy records before reimbursing the player.
