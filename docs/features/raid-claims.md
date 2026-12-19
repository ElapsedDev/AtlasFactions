# Raid claims

A raid claim is temporary faction land. It carries an expiration time alongside its normal ownership record. The raid-claim panel lets authorized members create and review these claims.

| Command | What it does |
| --- | --- |
| `/f raidclaim` or `/f rc` | Open the panel. The creation button attempts claims around your position. The list button opens the grid of existing raid claims. |

![The raid claim menu shows a 3,600-second expiry and capacity for two more chunks.](../assets/gameplay/raid-claims.png)

The `RAID_CLAIMS` upgrade limits the faction's **total active raid chunks**. At the bundled starting level the limit is two. With one active chunk, even a large radius can add at most one more. Everyone in the faction shares the allowance.

The spiral begins at the displayed chunk. Each step checks the current allowance and ownership. The first denied chunk, power limit or exhausted allowance stops the spiral. Successful chunks keep their original expiry. Clicking on your own permanent land leaves it permanent.

Raid claims use normal land and power rules. Creation spends no money or points. The legacy `cost` key remains readable for compatibility. In custom menus, use `<remaining>` for available chunks and `<seconds>` for the lifetime. The bundled timer is 3,600 seconds.

Radius one selects just the displayed chunk. Larger radii still respect the shared limit. Moving before clicking, changing faction, losing access or reloading settings can invalidate a pending request. Open the panel again to review the current location and allowance.

On Folia the spiral stops if the next chunk and the player belong to different region threads. Start a new claim from that region if there is still room in the faction's allowance.

```yaml
# menus.yml
raidclaims-settings:
  timer: 3600
  radius: 9
```
