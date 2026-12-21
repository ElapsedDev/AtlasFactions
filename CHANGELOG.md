# Changelog

## Community source release candidate

- Add `/f tasks` for assignments, group rotations, automatic check and mission progress, and officer review.
- Add `/f attendance` for timed check-ins, personal history, weekly results and group standings.
  Integrate both boards with the dashboard, role checks, reminders and existing faction JSON saves.
- Keep duty rewards and private AtlasGateway totals and webhook events opt-in. Revalidate delayed
  clicks and retain submitted work for review across deadlines and restarts.
- Save accepted wall and buffer checks with their duty credit at the same instant. Keep submissions
  pending after a clock rollback until approval can be recorded safely.
- Retry inactivity notices until a reviewer can receive them. Update older stock contribution cards
  while preserving custom lore.
- Stop ambiguous `all` assignments when a member has that name. Use `player:All` for one player
  or `*` for the faction.
- Save mission progress and duty credit together at the time of acceptance. A check or mission
  that also completes a duty can advance only quests that were unlocked before the action.
- Preserve the 24-hour inactivity notice cooldown across saves and restarts, including for factions
  with no assignments.
- Add opt-in player profiles, searchable recruitment listings, applications and recruiter review.
  Approval sends a normal invitation. Existing roster, ban and join rules still apply.
- Add configurable dashboard links, moderation, expiry, private notes and listing placeholders.
  Store drafts and decisions in existing JSON saves. Optional AtlasGateway sharing exposes
  faction listing choices, inbox counts and notifications without applicant text or identities.
- Preserve imported faction IDs, release application slots on disband and reject stale review clicks.
  Resolve reused names by account and reject malformed recruitment settings on reload.
- Keep concurrent invitations and audit records intact. Successful regular, directory and
  approval invitations close the matching application and update the linked faction's counts.
- Reject invalid application records before changing player history. Keep direct LFF invitations
  available when faction listings are off. Recheck drafts against current choices and text limits
  on publication, and keep live listings visible when staff repeat an unblock.
- Keep imported faction tags with spaces intact when applying or withdrawing from a card.
  Bind suggested answers and private notes to the selected faction and application so reused
  names and stale replies cannot redirect them.
- Keep the AtlasWeb reset prompt and unavailable message separate across configuration reloads.
- Add configurable raid reports, participant details, team statistics and staff-confirmed breaches.
  Keep the original timer commands and raid log intact.
- Add an interactive Faction Top board with verified history, comparisons, growth, peak value,
  time in first place, ranking categories and an optional payout countdown.
- Add dashboard shortcuts, ranking placeholders and private AtlasGateway competition views.
  Raid-end and breach webhooks require opt-in sharing. Update AtlasGateway before enabling it.
- Keep each Faction Top scan on its starting roster and prevent duplicate leadership credit
  when the clock moves backward. Recheck command restrictions on competition menu navigation.
- Save both factions' raid links and reports together. Reject incomplete raid records so the
  existing JSON recovery process can restore a valid backup.
- Keep active raids and history consistent in AtlasGateway and the raid menu when a raid
  ends on another Folia region during a refresh.

- Check personal EssentialsX returns even when players with `essentials.back.others`
  specify their own name. A cancelled warp no longer exempts a later return to that block.
- Apply a lower TNT Fill radius to open menus before the next load or return, even
  if the menu has yet to refresh.
- Keep the final EssentialsX `/back` claim check active when a nearby warp also
  moves to a safe block, including the saved return point.
- Require `factions.alts` for personal alt invitations accepted through `/f join`
  even during grace, with the roster disabled or with an existing roster spot.
- Close staff chest previews when storage changes size. Reopen to see the new slots.
- Recheck vault access on the selector and all three balance screens before
  acting on clicks and on refresh.
- Check registered EssentialsX `/back` aliases and namespaced commands. Leave other
  plugins' commands alone and keep pending returns protected during overlapping warps.
- Coordinate TNT vault transfers across region threads and reject staff removals
  above the balance. Strict fill checks the missing amount. Both fill routes now
  search partial chunks at the edge of the radius.
- Include the EssentialsX 2 adapter in both build profiles. Legacy b198 now
  recognizes EssentialsX 2.22.0 on GemSpigot 1.8.8. Bukkit still handles
  teleports when EssentialsX is unavailable.
- Respect false vanish metadata after players become visible. Check personal
  EssentialsX `/back` destinations after warmup and at the final Bukkit teleport,
  including safe landings across claim boundaries.
- Close staff chest previews when bypass or chest access ends. Clear open TNT
  balance views when the vault is disabled, preserving the stored balance.
- Charge the TNT vault only for items that fit in each dispenser. Returns use
  one slot at a time, respect remaining vault space and leave matching stacks intact.
- Keep the previous base region if the player disconnects, changes factions or
  loses access before the selection finishes.
- Recheck EssentialsX homes before removal. Give a moved or newly observed
  home its own grace period. Logging out keeps the deadline for an unchanged home.
- Close inventory inspection when teammates disconnect or access ends. Recheck
  faction access before loading or emptying dispensers, starting or cancelling
  missions, and assigning a random objective after the picker stops.
- Send alt invitations with the alt join command. Invited players with alt
  access can also accept through `/f join` without a regular roster spot.
- Prevent duplicate Vault charges for the same upgrade tier. Recheck faction
  access before spending points or money and before changing or disabling a shield.
- Keep active raids on their countdown when raid timers are disabled. Block new
  timers and renewals until the switch is enabled again.
- Suspend pending alt invitations through both join commands while alts are
  disabled. Preserve the invitation for later use.
- Deposit stacked creeper rewards up to the remaining TNT vault capacity and
  drop the excess without reducing an existing balance above the limit.
- Reject ordinary joins at the member cap with the roster off. Protect leaders
  during rotation and respect cancelled removals. Check bans and roster spots
  against the player joining, including when another player runs the command.
  Check alt and regular member limits separately when accepting invitations.
- Honor reserved tags on creation and rename. A cancelled rename keeps the reservation.
- Hide upgrades for disabled features and recheck availability before charging.
  Split stacked creeper TNT drops into normal stacks and spread large drops over multiple ticks.
- Add opt-out switches for missions, chests, Faction Top, raid timers, shield
  protection, strikes, base selection and utility commands. Honor the TNT vault
  and upgrade switches. Disabling the roster now also removes the roster check
  when joining. Existing storage and progress are preserved.
- Document feature switches, their defaults and limits in the wiki and printable
  handbook. Preserve the previous progression and PlaceholderAPI bookmarks.
- Explain achievement command delivery, distinguish empty reward lists from
  member lists and show when players can only view perks.
- Add optional tiered faction achievements, personal credit, seasonal and permanent honors,
  verified Faction Top records and configurable rewards under `progression.achievements`.
- Add level-based perk slots, achievement prerequisites, a management permission and raid
  and cooldown checks under `progression.perks`. Both features default to off.
- Connect both features to the dashboard, PlaceholderAPI and AtlasGateway. Update the
  gateway before enabling the new progression webhook events.
- Keep season data and action limits intact when no goal can advance. Apply raid
  locks to perk changes on both sides and explain unavailable choices in the menu.
- Paginate faction warps and show purchased and bonus capacity in the upgrade menu.
  Preserve travel and deletion above the limit while blocking new or replacement warps.
- Handle warp passwords on the player's scheduler even when travel is instant.
  Give each retry its own timeout, preserve both player JSON fields and cancel
  pending trips if the selected destination changes or disappears.
- Charge paid menu warps after the warmup, stop travel on payment failure and
  refund cancelled teleports. Report failed refunds for staff review.
- Disable restricted perk activations in the menu and clarify that the travel
  perk applies to AtlasFactions warmups. EssentialsX retains its own home delays.
- Illustrate every feature guide with in-game screenshots. Follow a patrol from
  the first wall check through a raid in the showcase and printable handbook.

- Support Paper 26.4.1 in the Modern JAR. Recognize calendar versions in server and API
  strings, update XSeries to 13.7.1 and declare the Modern material API so Faction Top
  counts configured blocks correctly. The Legacy JAR keeps its existing server targets.
- Keep territory checks active for new items that XSeries cannot identify. Verify Paper
  version detection in a fresh JVM as part of the automated test suite.
- Track faction chest clicks by inventory ownership across older and newer Bukkit versions.
  Preserve contents and records across renames. Log partial transfers and both sides of
  swaps, and skip cancelled clicks and clicks that move nothing.
- Recheck access to open faction chests, keep admin previews read-only and record only
  the items dragged into chest slots. Enforce `chest-settings.blacklisted-items` on new
  deposits. The shipped `STONE:0` entry now blocks stone. Set the list to `[]` to allow all items.
- Accept server material names missing from XSeries and resolve legacy variants such as
  `STONE:1` to granite. Record the actual items and quantities transferred through bundles,
  including partial stacks and successive clicks by different viewers.
- Keep tracker highlights specific to each faction and clear stale focus after disconnects
  and restarts. Send equipment on the viewer's owning thread and retry failed armor restores.

- Preserve selected base chunks across restarts so Faction Top, shields and defense checks
  can use them after a reload. If an earlier build already dropped the selection, run
  `/f setbaseregion` again from the base.
- Remove stale base selections at startup so reclaiming land cannot restore shield coverage
  or base-only Faction Top eligibility. Resume reminders when the last selected chunk is lost.

- Add a searchable VitePress wiki with player, server and developer guides. Check command,
  permission, placeholder and Gateway references against the source and include the wiki in
  the public source archive.
- Publish the verified wiki to GitHub Pages from `main` and link to it from the README.
- Add a visual showcase to the README and wiki with six in-game screenshots, a command
  preview on the homepage and an original pixel-art faction hall.
- Refresh the README and wiki with original pixel art, light and dark themes and quick links.
  Clarify key approval, faction action checks and command help. Validate command examples,
  permission tables and YAML excerpts against their source files before refreshing the indexes.

- Add optional faction levels and shared daily and weekly quests to `/f menu`. Configure
  XP sources, limits, streak bonuses, point rewards and minimum levels for quests and shop offers.
- Show personal credit in `/f levels` and `/f quests`. Preserve existing missions and save
  progression alongside faction data. Both features start disabled.
- Expose levels and quests through PlaceholderAPI and linked AtlasGateway snapshots.
  Add level and quest webhooks while keeping member contributions private by default.
- Use the registered command tree for automatic help. Hide disabled progression commands
  from automatic help and tab completion, including after a reload.
- Check quest eligibility once per action and leave unused source limits untouched.
  Keep started quest targets and payouts stable through reloads and validate saved completion history.
- Prevent point balances from wrapping or losing concurrent changes. Recheck point-funded
  upgrades before charging and show the actual reward when a faction reaches the balance limit.
  Preserve custom point deduction messages when reloading command descriptions.

- Add optional AtlasGateway with a separate Java runtime, authenticated faction snapshots,
  configurable Faction Top access and SQLite-backed webhook delivery.
- Add leader-approved, expiring API keys and `/f api` status and revocation. Keep membership
  statistics and coordinates opt-in and preserve existing gameplay JSON.
- Support Discord notifications and signed developer webhooks for defense, coordination,
  membership, bank activity and ranking changes. Include Compose and Pterodactyl setup files.
- Keep developer signing keys private to the operator and receiver. Support file-only pairing and
  TLS setup on hosting panels. Protect revoked keys across retries and allow offline self-revocation.
- Limit requests before authentication, split large updates by faction and enforce sync deadlines.
  Buffer events during link discovery, exclude older events from new subscriptions and avoid
  reporting initial member ranks as promotions or demotions.
- Revoke faction keys across leadership transfers and reject stale snapshots based on capture time.
  Resume interrupted syncs from the remaining factions and buffer events while approvals are pending.
  Bound request retry history, validate webhook ports and isolate malformed deliveries.

- Add faction alerts, presets, panic messages and optional raid warnings. Members can review
  recent alerts and choose their own notification settings.
- Add timed rally points and location pings with cross-world guidance and opt-in compass
  tracking. Live markers expire and stay out of faction saves.
- Add `/f defense` to the faction menu with live checks, shield and raid status, the current
  rally point, recent alerts and permission-aware shortcuts.
- Add `/f check` for independent wall and buffer checks with optional location verification,
  reminders, overdue notices and configurable pauses during grace and active shields.
- Add `/f checks [player]` for recent history and `/f checks top` for daily, weekly and seasonal
  rankings. Show completed checks in `/f contributions` and link the panel from `/f menu`.
- Apply defense command restrictions to both command roots, open menus and reminders. List
  the coordination commands on `/f help 10` and distinguish accepted requests from delivery.
- Retry interrupted reminders and announce each raid opening once. Protect recipient selection
  and base scans from concurrent changes. Use action-bar guidance on Folia without overriding compasses.
- Validate defense and coordination settings before applying defaults. Keep check tracking
  separate from the legacy metrics list so earlier builds can still load it.
- Add `/f menu` with configurable shortcuts that recheck permissions, territory rules and permanent
  faction restrictions when opened. Apply wilderness and ally command restrictions even when
  all other deny lists are empty.
- Add `/f activity` (also `/f playtime`) and `/f contributions` with daily, weekly and seasonal
  rankings. Track member sessions, combat, vault transfers, spawner placements, mission progress
  and player-attributed raid hits in the existing faction JSON.
- Show new members of a configured starting faction on first login. Keep alt membership and
  playtime in sync, credit contributions to the accepting faction and preserve current totals
  when events or saves arrive out of order.
- Skip invalid invitation IDs when displaying pending invitations so player saves still succeed.
- Leave claim ownership unchanged when a supplied player name cannot be found.
- Free alt slots when members are removed through `/f kick` or `/f ban`.
- Include the command test data in the public source ZIP and update the printable handbook.
- Check the description permission for `/f desc` independently of alt invitations.
- Require `factions.managewarzone` to unclaim WarZone land, including radius unclaims.
- Use `factions.vault` for `/f exp` help, matching the member commands.
- Release the owner restriction when the last named owner is removed, including at the owned claim limit. Ignore empty owner lists in older saves.
- Keep an explicit `/f neutral` choice across restarts even when the default relation is enemy.
- Show pending invites with `/f invite list` and joined alts in a read-only, paginated `/f alt list` menu.
- Fix `/f points clear` so it resets the target faction's points and preserves its strikes.
- Add [local command, permission and gameplay tests](docs/testing.md#command-and-gameplay-tests), including simulated raid deadlines, shield schedules and cooldowns.
- Keep live settings, home timestamps and faction rankings intact during saves. Preserve role changes in faction history.
- Preserve valid JSON on backup failures and recover the board and raid metadata together. A failed first save of a legacy board can retry without restarting. See [downgrade precautions](docs/storage.md#board-downgrades-and-recovery) before switching builds.
- Enforce raid allowances per chunk, recheck claim access and defender power on transfer, and remove lost land from base regions.
- Prevent simultaneous raid starts by one attacker. Honor custom phase thresholds through expiry and show the defender's opening value in both factions' raid histories.
- Retry incomplete value scans once, including failed spawner reads. Keep prior scores provisional after reload. Only current standings announce takeovers. Ties use faction IDs.
- Ignore cancelled mission events and clear completed objectives before dispatching rewards.
- Disable unconfigured shop offers, display the charged cost and distinguish command submission from confirmed delivery. Flag exceptions and partial dispatch for staff review.
- Add a GitBook-style handbook with individual feature pages, menu layouts, configuration examples, and a printable edition.
- Build the Modern distribution using public dependency repositories. Build the three Legacy NMS modules against locally provisioned Spigot implementations. Additional integrations can be enabled with separately supplied, checksum-verified APIs.
- Include upstream notices, installation instructions and a history-free source package.
- Remove obsolete activation settings and the unused bot template. Upgrades clear the retired key from the main configuration.
- Check map claim coordinates relative to the player's current chunk and record the actual claimed chunk for map and line claims.
- Route vault menu transfers through the same command handlers as typed commands. Handle rejected economy transfers, partial inventory operations and fractional bank balances.
- Update the bundled Apache Commons Lang to 3.18.0 to pick up the fix for CVE-2025-48924.
- Apply normal damage protection in worlds named Arenas. Servers that want a PvP exception can configure worldsIgnorePvP.
