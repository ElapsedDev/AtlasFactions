# Raid timers and grace

Raid timers track the attacking faction and the defending base. Cooldowns and configured phases control what happens during and after a raid.

| Command | What it does |
| --- | --- |
| `/f raid`, `/f raidinfo <faction>` | Inspect raid activity or look up the attacker, target, and remaining raid grace for a faction. |
| `/f raidcontrol` | Open the staff raid-control panel. |
| `/f grace`, `/f sotw`, `/f lockspawners` | Staff toggles for server-wide grace, start-of-the-world mode, and spawner locking. |

Use `raidtimer-settings` in `menus.yml` for raid phases and cooldowns. Server-wide grace also affects roster changes and recruitment.
