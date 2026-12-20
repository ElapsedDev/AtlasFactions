# AtlasGateway

Use AtlasGateway when a website, bot or Discord channel needs faction updates. One gateway pairs with
one Minecraft server. Install either Legacy or Modern in Minecraft. Run the optional gateway in a
separate Java 17+ process. Both can share a machine. The plugin opens no HTTP port and keeps its JSON
files. The gateway serves a copy of the latest state and delivers notifications.

**Panel users can complete every step with the file manager.** No environment variables are
required. Keep the gateway directory private, including backups and panel file access.

When upgrading a preview installation, update both JARs, starting with the gateway. Keep the
existing keys and database. The gateway adds a small retry table automatically. Both processes
need the update to measure snapshot age from capture. Update AtlasGateway before enabling
progression events. Older versions reject sync batches containing unfamiliar events.

[Panel setup](#pterodactyl) · [API client](gateway-client.md) · [HTTP reference](#http-api) · [Webhooks](#discord-and-developer-notifications)

## First connection

1. Build with `./gradlew :gateway:build` or use the gateway from a release. Copy
   `build/libs/AtlasGateway-<version>.jar` into its own private directory as `AtlasGateway.jar`.
2. From that directory run `java -jar AtlasGateway.jar`. The first start creates
   `gateway.properties`, a random `gateway.key` and `gateway.db`. Use `--init` to prepare the settings
   and key without starting a listener.
3. Copy the key file securely to `plugins/Factions/gateway.key`. Keep it accessible only to the
   service account. The plugin reads the file on its next connection.
4. In `plugins/Factions/config.yml` set `gateway.enabled: true` using the nested section below.
   Leave the URL unchanged if both processes share the host network. Otherwise use the gateway's
   HTTPS origin, such as `https://api.example.org`. Run `/f reload`.
5. Grant trusted leaders `factions.api`. Give them `factions.api.hooks` too if they may send faction
   events to external services. Both permissions default to false. A non-alt leader can check
   `/f api` for the sync status.

~~~yaml
# config.yml
gateway:
  enabled: true
  url: "http://127.0.0.1:8787"
  interval-ticks: 5
  timeout-ms: 3000
  event-queue: 1000
  member-stats: false
  coordinates: false
  top-entries: 10
~~~

Choose 2–100 ticks between sync attempts, 1,500–10,000 ms for the total deadline per HTTP request and
1–10,000 queued events. Set `top-entries` to 0 to omit rankings or up to 100 to include them.
Enable `member-stats` to include current non-alt members' UUIDs and tracked season totals. Enable
`coordinates` only if faction webhooks may send the world and position of a rally, ping or panic.
Webhook subscriptions are independent of personal in-game mutes.

## Hosting

### Same host

Keep the loopback listener. Put a TLS reverse proxy or a Cloudflare Tunnel on the
gateway side. Route public HTTPS requests for `/v1/` to the gateway. Restrict `/internal/v1/sync`
to the Minecraft server. Keep the two clocks within 30 seconds. For separate hosts, allow the
plugin to reach that route over HTTPS. The plugin refuses redirects and remote plaintext HTTP.

### Pterodactyl

Ask the panel administrator to import the [egg](https://github.com/ElapsedDev/AtlasFactions/blob/main/gateway/deploy/egg-atlasgateway.json)
into a nest. Create a separate Java server with a port, CPU and memory limits, upload
`AtlasGateway.jar`, and configure TLS before startup. The egg sets the bind address and allocation port.
Each container has its own loopback interface. Use the HTTPS hostname from Minecraft.

1. In the gateway server's **Files** tab, open `gateway.properties`. Keep the bind address and port
   assigned by the egg.
2. For direct HTTPS, upload the certificate and private key as `server.p12`. Set
   `tls-store=server.p12` and create `tls-password.txt` beside the JAR with the password on one line.
   If the host terminates TLS, have the administrator restrict the allocation to that proxy first,
   then set `private-proxy=true` instead. A public HTTP allocation exposes credentials.
3. Start the gateway. Securely copy the generated `gateway.key` into the Minecraft server's
   `plugins/Factions/` directory, set the HTTPS URL in the plugin config and run `/f reload`.
4. For Discord, continue to [Approve a key](#approve-a-key). For a custom developer receiver,
   configure its alias and share the generated receiver key only with that service's operator.

### Docker Compose

Place the JAR alongside [compose.yaml](https://github.com/ElapsedDev/AtlasFactions/blob/main/gateway/deploy/compose.yaml).
Create a private writable data directory and run the following on a Linux host as the service user.

~~~sh
mkdir -m 700 data
export ATLAS_UID=$(id -u) ATLAS_GID=$(id -g)
docker compose up -d
~~~

The Compose example publishes port 8787 only on host loopback. Pair with `data/gateway.key`.
Keep other containers off its network. Proxy public HTTPS to the host loopback port.

### Direct HTTPS

Set `tls-store` to a PKCS12 file containing the private key and certificate chain,
save the password in a private one-line `tls-password.txt` beside the JAR, and choose the desired
`bind` and `port`. Without TLS, the gateway refuses a non-loopback bind unless the owner explicitly
enables `private-proxy`.

### Optional overrides

Hosts that support environment variables can override the corresponding
files or properties with `ATLAS_GATEWAY_KEY`, `ATLAS_TLS_PASSWORD`, `ATLAS_BIND`, `ATLAS_PORT` and
`ATLAS_PRIVATE_PROXY`. A custom pairing key must match in both processes. Use 32 random bytes
encoded as unpadded base64url.

Limit request sizes and rates at the proxy. Disable response caching and redact Authorization,
request bodies and secret URLs from access logs. Keep database files, keys, TLS material and
backups outside public directories. Gateway rate limits and CPU limits cannot protect a shared
network link from saturation. Arrange upstream DDoS protection with your host for the Minecraft port.
[Cloudflare origin protection](https://developers.cloudflare.com/fundamentals/security/protect-your-origin-server/)
and [proxied ports](https://developers.cloudflare.com/fundamentals/reference/network-ports/).

## Approve a key

The non-alt faction leader needs `factions.api` for reads and also `factions.api.hooks` for webhook management.
**Never approve someone else's fingerprint.** Approval gives the token holder access to your faction.
Keep the token and fingerprint private.

1. As leader, use your own trusted private client to send `POST /v1/keys` with an empty body. Save the returned `token`
   securely. It has no access yet. The response also contains a case-sensitive `fingerprint`.
2. In game, run `/f api read <fingerprint>` for faction reads or `/f api hooks <fingerprint>`
   for reads and webhook management. Use the fingerprint from your own response.
   Never paste the token or webhook URL into a game command.
3. Send `Authorization: Bearer <token>` on subsequent calls. Check `GET /v1/faction` after sync.
   Wait for a successful response before relying on the key. Each fingerprint binds once. Use a new key to change scope.
4. Use `DELETE /v1/key` to retire that key or `/f api revoke` to revoke all keys for your
   faction on the next sync. Expiry and revocation remove associated hooks and queued deliveries.
   Revocation covers the faction across leadership changes. The plugin also invalidates old keys
   after a transfer, even if the original leader returns between syncs. A disband invalidates access.
   Granting a permission authorizes
   issuance. Revoke existing keys separately when withdrawing that permission. The gateway can
   process self-revocation even when Minecraft is offline. Retired fingerprints cannot be reused.

## HTTP API

All responses use JSON. Send JSON bodies with `Content-Type: application/json`. Query strings
are rejected. The key determines the faction. There is no faction selector, console or RCON route.

| Request | Result |
| --- | --- |
| `POST /v1/keys` | Generate an inactive key and fingerprint. No login required. |
| `GET /v1/faction` | Tag, description, open recruitment, member count, points, shield, raid timer, enabled checks, optional contributions and progression, and sample time. |
| `GET /v1/raids` | Active raid summaries for the linked faction, including both attacking and defending. |
| `GET /v1/raids/history` | Up to 20 recent completed raid reports, newest first. |
| `GET /v1/top/history` | The linked faction's latest 96 complete samples at most, plus available growth, rank movement, peak, leadership time and optional payout deadline. |
| `GET /v1/top` | Ordered rows with tag, score and verification state from the existing Faction Top ranking. Requires a key unless public access is enabled. |
| `DELETE /v1/key` | Revoke the current key. |
| `GET /v1/hooks` | List faction subscriptions with masked destinations and failure counts. Requires hooks access. |
| `POST /v1/hooks` | Create a subscription and return its ID and masked settings. Requires hooks access. |
| `DELETE /v1/hooks/<id>` | Remove a subscription and pending deliveries. Requires hooks access. |

Times are Unix milliseconds. Each check has `remainingMs`, `paused` and, after a confirmation,
`lastCheck`. Subtract elapsed time only while running. Treat faction text as untrusted in clients.
The service returns 400 for invalid input, 401 for an inactive or expired key, 403 for missing scope,
409 for a subscription limit, 413 for oversized requests, 415 for a wrong content type, 429 for rate
limits and 503 for missing or stale snapshots. A webhook request may contain up to 4 KiB.

### Private competition snapshots

Update AtlasGateway before enabling either switch. Set `raid-reports.gateway` or `factiontop-settings.history.gateway` in `factions.yml`. Both are off by default. The three history and raid routes always require an approved key, even with public standings. They use the same fresh snapshot as `GET /v1/faction`. Disabled sections are omitted there and their routes return 404. Stale snapshots return 503.

- `raids` and `raidHistory` contain attacker and defender tags, start and end times, last hit, last kill, breach time, result, hit count, kills by side, participant count and truncation flag. They omit identities and coordinates. Times use Unix milliseconds, with zero for events that have not happened. Missing measurements omit `opening` or `closing`.
- `topHistory.samples` contains `time`, `rank` and `score`. The summary may include `peak`, `leadMillis`, `hour`, `day`, `movement` and `payoutAt`. These are historical observations. Use a fresh verified ranking before awarding prizes.
- `BASE_BREACHED` follows staff confirmation and `RAID_ENDED` carries the classification. Both go to eligible subscriptions on both sides. The existing raid-start alert has its own settings.

## Discord and developer notifications

Create a webhook in the intended Discord channel. With a hooks key, send the following JSON to
`POST /v1/hooks`, substituting the private URL. No Discord bot is required.

~~~json
{
  "destination": "https://discord.com/api/webhooks/<id>/<token>",
  "events": ["WALLS_CHECKED", "WALLS_OVERDUE"],
  "template": "{player} {detail}",
  "color": 3588972,
  "cooldown": 10
}
~~~

Use separate subscriptions for different channels or cooldowns. The cooldown is per subscription
in seconds (0–86,400). The decimal embed color may range from 0 through 16,777,215. Templates accept
`{type}`, `{faction}`, `{player}` and `{detail}`. If the operator permits mentions, add a `role`
string containing one Discord role ID. Automatic user and mass mentions are disabled.
[Discord webhook reference](https://docs.discord.com/developers/resources/webhook).

| Category | Events |
| --- | --- |
| Defense | `WALLS_CHECKED`, `BUFFERS_CHECKED`, `WALLS_OVERDUE`, `BUFFERS_OVERDUE` |
| Coordination | `ALERT`, `PANIC`, `RAID`, `RALLY_SET`, `RALLY_CLEARED`, `PING` |
| Membership | `MEMBER_JOINED`, `MEMBER_LEFT`, `PROMOTED`, `DEMOTED` |
| Progression | `LEVEL_UP` with the new level in `detail`, `QUEST_COMPLETED` with the quest ID in `detail` |
| Competition | `BASE_BREACHED`, `RAID_ENDED`, `TOP_CHANGED` for a verified rank change, `BANK` for member bank records |
| Achievements and perks | `ACHIEVEMENT_UNLOCKED` and `PERK_ACTIVATED` carry the entry ID in `detail`. `PERKS_RESET` has an empty detail. |

When [faction progression features](features/faction-progression.md) and `progression.gateway` are enabled,
`GET /v1/faction` includes a `progression` object with `season`. Levels add `level`, `xp` and
`nextLevelXp` (the cumulative threshold, or zero at maximum). The `quests` array gives each
objective's `id`, `name`, `source`, `period`, `minimumLevel`, `progress`, `target`, `complete`,
`locked`, `streak`, `resetsAt` (Unix milliseconds), `rewardXp` and `points`. Direct member XP
appears separately as `progression-xp` in `contributions` only when member statistics and
`gateway.member-stats` are also enabled. Disable `progression.gateway` to omit these fields
and stop publishing progression events. The target and rewards reflect the faction's current quest
period. Completed quests show the XP and points credited, even after a configuration reload.

Each enabled feature adds fields to `progression`. Check for their presence before rendering a dashboard.

| Field | Contents |
| --- | --- |
| `achievements[]` | `id`, `name`, `tier`, `source`, `progress`, `target`, `permanent`, `complete`, `completedAt` (Unix milliseconds, zero until completion), `rewardXp`, `points`, `badge` and `title` |
| `perkSlots`, `nextPerkChange` | Total slots and the cooldown deadline in Unix milliseconds, zero before the first change |
| `perks[]` | `id`, `name`, `category`, `minimumLevel`, `effect`, `bonus`, `unlocked` and `active` |

Hidden objectives stay private until earned. Snapshots omit individual achievement credit and
console commands. An unlocked perk can still be unavailable during a cooldown or raid.
Players manage perks in game. API keys cannot activate or reset them.

To follow rewards, use `["ACHIEVEMENT_UNLOCKED", "PERK_ACTIVATED", "PERKS_RESET"]` as the
subscription's `events` list. A template such as `{faction} · {type} {detail}` also works for
Faction Top awards, where `player` is empty. Use the entry ID in `detail` to look up its
display name in the latest snapshot.

Gameplay settings still apply, including raid alerts and overdue reminders. For an external developer
receiver, the operator adds a line such as `target.audit=https://example.org/atlas` to
`gateway.properties`. Use the default HTTPS port or specify a port from 1 through 65535.
Restart the gateway and use `"destination": "audit"`. Only trusted operators
can choose these HTTPS endpoints. Only allow targets intended for all authorized factions.
User-supplied URLs are limited to Discord's webhook path. Redirects are disabled.

The gateway generates `webhook-audit.key` for the `audit` alias at startup or during `--init`.
Give this file only to the trusted receiver operator. Each alias has its own key. Subscription
owners never receive it through the API. When upgrading from a preview with per-subscription
secrets, switch the receiver to the generated alias key before resuming deliveries. To rotate it,
stop the gateway, replace the key with a fresh 32-byte base64url value without padding, update the
receiver and restart.

Developer receivers get `id`, `time`, `type`, `tag`, `player`, `detail`, `factionId` and
`subscriptionId` as JSON. A bank event uses the member UUID in `player`. Verify
`X-Atlas-Signature` over the raw bytes using the target's key before processing the body.
Use the signed `factionId` to identify the faction across renames. Use `subscriptionId` to identify
the route. Keep identifiers scoped to this server and season.

~~~python
import base64, hashlib, hmac, time

def verify(secret, headers, raw_body):
    stamp = headers["X-Atlas-Timestamp"]
    if not stamp.isascii() or not stamp.isdigit() or len(stamp) != 13:
        return False
    if abs(time.time() * 1000 - int(stamp)) > 30000:
        return False
    message = b"event\n" + stamp.encode("ascii") + b"\n" + raw_body
    digest = hmac.digest(secret.encode("ascii"), message, hashlib.sha256)
    expected = base64.urlsafe_b64encode(digest).rstrip(b"=")
    return hmac.compare_digest(expected, headers["X-Atlas-Signature"].encode())
~~~

Deduplicate by event ID and return 2xx promptly. A subscription only receives events newer
than its creation time. The plugin uses signed gateway time to allow for clock differences.
Events at the subscription boundary may be skipped when the timing is uncertain.
A timeout after a successful delivery can produce a duplicate. Temporary errors, 408, 429 and 5xx
responses retry with exponential backoff. Numeric
`Retry-After` values can extend that delay. Pending deliveries survive a gateway restart and wait
for current faction state. The gateway retires a malformed delivery and counts a failure for its
subscription so other subscriptions can continue. A delivery already in flight may finish during revocation.

## Operating limits and recovery

Restart the gateway after editing `gateway.properties`. Unknown settings stop startup.

| Property | Default | Purpose |
| --- | --- | --- |
| `bind` | `127.0.0.1` | Listen on loopback unless the deployment requires another interface |
| `port` | 8787 | Listener port |
| `tls-store` | empty | PKCS12 file for direct HTTPS |
| `private-proxy` | false | Allow plain HTTP behind a restricted TLS proxy |
| `workers` | 8 | HTTP worker threads, 2–64 |
| `requests-per-minute` | 120 | Per key, anonymous peer and failed authentication peer, 1–60,000 |
| `peer-requests-per-minute` | 1200 | Total public requests per connecting address before authentication, 1–60,000 |
| `sync-requests-per-minute` | 1200 | Independent sync requests per connecting address before reading bodies, 1–60,000 |
| `stale-seconds` | 30 | Maximum age from capture, including queue and transfer time, 5–300 seconds |
| `key-days`, `keys-per-faction` | 90, 10 | Key lifetime in days (1–365) and maximum keys (1–50) |
| `public-top` | false | Allow anonymous ranking reads |
| `discord`, `allow-role-mentions` | true, false | Enable Discord destinations and explicit role pings |
| `events` | `*` | Comma-separated event names, `*` for all or empty to disable |
| `hooks-per-faction` | 5 | Subscriptions per faction, 1–20 |
| `hook-queue` | 10000 | Global queued deliveries, 1–100,000 |
| `hook-attempts`, `hook-timeout-ms` | 6, 5000 | Maximum attempts (1–10) and timeout (500–15,000 ms) |

A reverse proxy shares its peer budgets across clients. Size these budgets for the expected traffic
and apply individual client limits at the proxy. Each page of a sync counts as one request.
Allow enough requests to refresh all pages within `stale-seconds`. If the gateway returns 429,
the plugin waits for the indicated retry interval and resumes with fresh copies of the remaining
pages. A low limit can still leave factions temporarily unavailable.

The plugin retries with backoff. It buffers events during connection and pending approvals,
then sends only those for verified linked factions. The queue is in memory. A reload or restart can lose
unacknowledged notifications and key requests. Full queues log a warning and drop new notifications.
Confirm key changes at the API. The gateway retains issued fingerprints and their grant receipts
permanently. A separate retry history covers the 64 outstanding requests the plugin can queue.
Event deduplication lasts 24 hours.

Sync supports up to 2,048 linked factions. The plugin splits large updates by faction into signed
requests of at most 4 MiB. If an individual faction exceeds that limit, its member totals and, if
necessary, description are omitted with a warning. Key changes and alerts continue to sync.

For a sync failure, check the URL, key, clocks, proxy routing and TLS trust. For a compromised sync
key, stop both services, replace the key on both sides and review all subscriptions. The gateway
database contains private webhook credentials. Back it up with the gateway stopped. Keep it paired
to its original server. Never reuse it for another server or a reset season with recycled identities.
