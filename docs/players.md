# Your first faction

Start with `/f help`. The examples use the default rules and the tag `Ember`. Your server may change costs, roles, territory restrictions and available features.

## Find a team

Use `/f recruit` to see which factions are recruiting or `/f lff edit` to prepare a [looking for faction profile](features/recruitment.md). Only published listings appear in the directories.

## Invite a friend

1. Run `/f create Ember`. If you would rather join a team, ask its leader for an invitation and skip to step 3.
2. As the founder, run `/f roster add Alex` and then `/f invite Alex`. Replace Alex with your friend's exact name. Outside grace time, the default rules require a [roster spot](features/faction-roster.md) as well as an invitation.
3. Alex runs `/f join Ember`. Check `/f menu` together. If joining fails, check the [invitation and ban list](features/invitations-and-bans.md) before resending the invite.

## Claim a home

Stand on the land you want. Run `/f map` to inspect nearby chunks. Check `/f power` and run `/f claim` on available land. Check the map again to confirm ownership. The [claims guide](features/land-claims-and-power.md) explains power limits and overclaiming.

Use `/f sethome` in your claim and test `/f home`. Share a [warp](features/homes-and-warps.md) for other locations. If a member cannot build or move a home, check [faction permissions](features/ranks-and-permissions.md).

## During a session

![Iris in diamond armor fighting outside the water-covered base beside a stack of TNT.](assets/gameplay/pvp.png)

In this [practice raid](showcase.md#under-attack), Grove has reached Ember's west wall. Use `/f panic` to call for help at your position or follow a teammate's rally point with `/f rally`.

| Goal | What to do |
| --- | --- |
| Get oriented | Open [`/f menu`](features/faction-dashboard.md). Check `/f activity` for playtime and combat statistics. Moderators can review `/f contributions` by default. |
| Stand watch | Have a leader [mark the base](features/base-regions-and-shields.md). Inspect the walls in person, then confirm `/f check walls` in a base chunk. Inspect the surrounding claims and confirm `/f check buffers` on eligible land outside the base. |
| Call for help | Open [`/f defense`](features/coordination.md) to check raid and shield status. A moderator can use `/f alert East wall needs help` and `/f rally set`. Check `/f rally` for the location. |
| Earn rewards | On servers with [progression](features/faction-progression.md) enabled, check `/f quests` and `/f levels`. Quests progress automatically. Check `/f achievements` and `/f perks active` for honors and bonuses when enabled. [Missions](features/faction-missions.md) run separately. |
| Compare factions | Use [`/f top`](features/faction-top.md). Check whether the displayed values have been verified before comparing ranks. |

Missing an option? Try its [command](commands.md) and share the denial message with a staff member. Menus show shortcuts only when the destination is available.
