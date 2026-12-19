# Faction Disguise

**Retired feature.** The old disguise system let players appear as mobs. The community build registers no disguise command and includes no working disguise provider. Members cannot apply or remove a disguise through Atlas Factions in this release.

![Trying the retired disguise subcommand returns an unknown command message and a hint to open faction help.](../assets/gameplay/faction-disguise.png)

| What you might find | What it means |
| --- | --- |
| `commands.disguises` in `factions.yml` | A reserved setting. Changing it to true does not activate a command. |
| `disguise-settings` in `menus.yml` | Legacy menu definitions, including the mob choices and the remove-disguise item. |
| A disguise value in old faction data | The JSON store preserves the value across saves for downgrade compatibility. It has no visual effect. |

The shipped default is shown below. Installing LibsDisguises does not restore the retired Atlas adapter.

```yaml
# factions.yml
commands:
  disguises: false
```
