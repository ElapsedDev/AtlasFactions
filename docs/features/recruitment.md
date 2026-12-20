# Looking for a faction

Use `/f lff` to find players or `/f recruit` to find a faction. Both directories work before you join a team. Members can also use [the dashboard](faction-dashboard.md). You can apply without publishing a player profile.

## Publish a player profile

1. Open `/f lff edit` and choose up to eight roles. For example, run `/f lff edit role Cannoner` and `/f lff edit role Base Builder`. Select a role again to remove it.
2. Set optional fields with `/f lff edit region EU`, `/f lff edit zone UTC+1`, `/f lff edit schedule Weekends` and `/f lff edit experience Competitive`. Add a short introduction with `/f lff edit about I build walls on Saturdays`. Use `-` as the value to clear a field.
3. Preview your private draft with `/f profile`. If you want to share your server kills, deaths and K/D, use `/f lff edit stats on`. These counters are captured when you publish. Use `/f lff edit stats off` to turn them off.
4. Run `/f lff publish` while factionless with at least one role selected. Players with access can now see your listing and open it with `/f profile Alex`. Keep contact details and personal information out of public text.
5. Use `/f lff remove` to hide the listing and keep the draft. Editing also hides it. Joining a faction withdraws your listing and outstanding applications. Leaving that faction keeps the draft private.

## Recruit for your faction

Run `/f recruit edit` to set the roles you need and describe the team. The editor accepts the same fields as the player editor except for statistics. Try `/f recruit edit role Wall Checker` and `/f recruit edit about We check buffers before raids`.

Use `/f recruit open` to list the faction and `/f recruit close` to stop new applications. Existing applications stay in the inbox. The listing is separate from the faction's open-join setting. A card can show the latest verified [Faction Top](faction-top.md) rank and value when history and viewer access allow it.

Both directories support a single filter at a time. Try `/f lff browse role Base Builder` or `/f recruit browse region EU`. The filter button also offers schedule, zone and experience. To invite a listed player directly, use `/f lff invite Alex` or the invite button on their card. Both work when the server enables player profiles and turns off faction listings. Recruiter permissions, rank, roster and ban checks still apply.

## Apply and review

Run `/f apply Ember` to see the questions. With the bundled questions, reply with `/f apply Ember Base Builder | Weekends`. Separate answers with a vertical bar. A server with no questions accepts the first command immediately. Applicants must be factionless, eligible for an invitation and free of an existing invitation or active application to the same faction.

For a faction tag with spaces, choose **Apply to faction** on its card in `/f recruit`. Click the suggested command in chat and add your answers after the space. Keep the `#` suffix on the tag. It ties your reply to the faction you selected. If another faction takes the tag, reopen the directory and select the team again. To withdraw, use the card in `/f applications mine`.

| Command | Who can use it and what happens |
| --- | --- |
| `/f applications mine` | Review your answers, deadlines and outcomes, including decisions made while offline. |
| `/f applications withdraw Ember` | Withdraw your pending or shortlisted application. Use the current faction tag. |
| `/f applications` | Recruiters see the faction's pending and shortlisted applications. Select a player to view answers. |
| `/f applications note Alex Strong builder` | Replace the private recruiter note. The applicant cannot see it. |
| `/f applications shortlist Alex` | Keep the application in the inbox until a decision, withdrawal or expiry. |
| `/f applications decline Alex` | Close the application without an invitation. |
| `/f applications accept Alex` | Send a regular invitation. A failed invite leaves the application open. |
| `/f applications history` | Review recent closed applications by player, date and status. Answers and notes are hidden here. |

To **add a note from a card**, open the application, choose **Add a private note** and append your text to the suggested command. Keep the `#` suffix on the player name. This selects the exact application you reviewed, even if another account now uses that name. If the application changes while you type, reopen it before saving a note.

Only your latest suggested application or note command works. Reopen the card after signing out, changing factions or a successful configuration reload. You can still type commands without a suffix to look up a faction or player by their current name.

An invitation from `/f invite Alex`, `/f lff invite Alex` or `/f applications accept Alex` marks that faction's pending or shortlisted application as **Invited**. Other factions' applications stay open until the player joins, withdraws or reaches the deadline. If an applicant withdraws and reapplies while you are reviewing an older card, open the new card to make a decision.

Closing recruitment keeps the inbox intact. Disbanding the faction withdraws its open applications and frees the players' slots. Reusing a faction tag does not restore those applications.

When the [roster](faction-roster.md) is enabled outside grace, reserve the spot first with `/f roster add Alex`. The applicant still decides whether to use `/f join Ember`. An invited status records the decision, even if that invitation is later revoked. Alt accounts cannot publish, apply or manage recruitment.

![The regular invite flow shows Iris added to the roster, invited and listed among pending invitations.](../assets/gameplay/invitations-and-bans.png)

The chat above shows the regular invitation flow. After approval, use `/f invite list` to check for the same pending invitation.

## Access and moderation

The player kit includes `factions.profile`, `factions.lff`, `factions.recruit`, `factions.apply` and `factions.applications`. Recruiters also need `factions.recruit.manage`, the configured minimum role, `factions.invite` and the faction's invitation access. Granting the management node alone does not give an ordinary member the inbox.

Staff with `factions.recruit.admin` can use `/f recruitadmin remove player Alex` to hide a listing or `/f recruitadmin block player Alex` to suspend a participant and withdraw outstanding applications. Use `/f recruitadmin block faction Ember` to suspend a faction listing. Replace `block` with `unblock` to allow future publication. Removing a listing preserves any block. Unblocking allows the owner to publish again and keeps the draft private. Repeating `unblock` on a live listing leaves its original expiry in place.

Name lookups prefer the online account. For offline players, profile searches consider published listings and recruiter decisions consider open applications to your faction. A private draft cannot hide another player's public card. If several offline participants share a name, use the player's full UUID in place of `Alex` for moderation.

## Server settings

Edit `recruitment` in `factions.yml`. The [feature switches](../feature-toggles.md#recruitment) control visibility and sharing. Customize the directory, cards, buttons and dashboard links in [menus.yml](../menus.md).

Use unquoted `true` and `false` for switches. Keep choices and questions as YAML lists of strings. A reload with a malformed section, switch or list retains the previous configuration. For instant applications, explicitly set `questions: []`.

| Key | Default and limits |
| --- | --- |
| `manage-role` | `moderator`. Choose a recognized faction role. |
| `roles`, `regions`, `time-zones`, `schedules`, `experience` | Each list accepts 1 to 24 distinct choices up to 32 characters. Use the same choices for both directories. |
| `questions` | Two questions. Supply up to four, each up to 100 characters without a vertical bar. Use `[]` for instant submission. Existing applications keep the original questions. |
| `listing-hours`, `application-hours` | 72 and 48 hours respectively. Each accepts 1 to 720. |
| `publish-cooldown-seconds`, `apply-cooldown-seconds` | 300 per listing and 60 per applicant. Set either to 0 to disable that delay. Maximum 86400. |
| `max-pending`, `inbox-limit` | Five active applications per player and 50 per faction. Limits are 1 to 10 and 1 to 200 respectively. |
| `history-limit` | 20 entries per applicant, at least `max-pending` and at most 50. Older closed entries leave the history as new ones arrive. This also limits the faction's history view. |
| `text-limit` | 96 characters per introduction, answer or note. Configure 1 to 160. Use plain text. The client may further limit the total command length. |

### After a settings change

The next time you publish a player or faction draft, the server checks every choice and the introduction against the current settings. If a choice was removed, replace it or clear that field. For example, use `/f lff edit region -` to clear an old region. Shorten the introduction if the text limit changed. A failed attempt keeps the draft and starts no new cooldown.

If applications fail only for an imported faction, ask an administrator to check its [stored tag and founding time](../storage.md#recruitment-data).

Drafts, answers and notes are stored in the server's JSON files. Administrators with file or command log access may see them. [AtlasGateway](../gateway.md#private-recruitment-snapshots) sharing is off by default and only publishes structured faction listing fields and aggregate counts.
