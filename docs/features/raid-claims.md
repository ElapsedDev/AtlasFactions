# Raid claims

A raid claim is temporary faction land. It carries an expiration time alongside its normal ownership record. The raid-claim panel lets authorized members create and review these claims.

| Command | What it does |
| --- | --- |
| `/f raidclaim` or `/f rc` | Open the panel. The creation button attempts claims around your position. The list button opens the grid of existing raid claims. |

The RAID_CLAIMS upgrade limits the number of raid chunks. The bundled timer is 3,600 seconds. The menu displays a configurable price, but the current creation handler does not debit it. Factor that into your server's raid rules.

```yaml
raidclaims-settings:
  timer: 3600
  radius: 9
```
