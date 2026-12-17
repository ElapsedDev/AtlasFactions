# Land claims and power

Each claim assigns a Minecraft chunk to a faction. Check the map and your power before expanding. Overclaiming also depends on server rules and the defending faction's land and power.

| Command | What it does |
| --- | --- |
| `/f claim`, `/f autoclaim` | Claim the current chunk or toggle claiming as you move. |
| `/f claimline 4 north` | Attempt a straight line of four chunk claims. |
| `/f unclaim`, `/f unclaimall` | Release a chunk or the faction's territory. |
| `/f power [player]`, `/f lowpower` | Check power or find members with low power. |
| `/f owner [player]`, `/f ownerlist` | Manage or display the owners assigned to the current claim. |

## Overclaiming

Server owners can change `faction-settings.allow-overclaim` in `factions.yml`. With overclaiming enabled, an eligible faction can take an exposed chunk when the defender owns more land than its rounded power. A border chunk has a different owner on at least one of its four sides. Diagonal contact alone does not count.

For example, a defender with two chunks and one power can lose a border chunk. At one remaining chunk it has enough power to protect that land. Allies, truce partners, safe zones and war zones remain protected from ordinary overclaims. Normal permissions, attacker power, world restrictions, buffers and claim limits still apply.

Each transfer rechecks the defender's remaining land after protection plugins have run. Automatic and radius claims also check the player's current claim access for each chunk. Losing that access disables automatic claiming at the next territory crossing. Temporary raid claims keep their separate raid permission.
