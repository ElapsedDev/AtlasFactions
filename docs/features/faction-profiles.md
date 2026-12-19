# Faction profiles

A faction starts with a tag and a leader. Other players can look up that tag to see who they are dealing with.

| Command | What it does |
| --- | --- |
| `/f create <tag>`, `/f tag <tag>` | Create your faction or rename it. A reserved tag belongs to the player it was reserved for. |
| `/f desc <text>`, `/f description <text>` | Set the faction description. Both aliases use the `DESCRIPTION` faction permission. |
| `/f title <player> <title>` | Give a member a title. |
| `/f list`, `/f show [faction]`, `/f status` | Browse factions, inspect a profile, or see your members' power and last activity. |
| `/f open [yes/no]`, `/f leave`, `/f disband` | Change invitation policy, leave a faction, or dissolve it. Disbanding affects the whole faction. |

![Ember’s profile lists the faction description, shield status, land, power and members.](../assets/gameplay/faction-profiles.png)

Owners can customize profile lines under `show` and the directory under `list` in `factions.yml`.
