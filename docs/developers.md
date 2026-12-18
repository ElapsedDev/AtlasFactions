# Build an integration

| Where your code runs | Start here |
| --- | --- |
| Website, bot or external service | [AtlasGateway client](gateway-client.md) for faction snapshots and rankings, [webhooks](gateway.md#discord-and-developer-notifications) for notifications |
| Bukkit plugin on the same server | [Core Java API](core-api.md) for live faction objects |
| Scoreboard or chat formatter | [PlaceholderAPI](placeholders.md) for display text |

## Use the Java API

Build the [matching distribution](install.md) and place a local copy at `libs/AtlasFactions.jar` in your addon project. Use it as a compile-only dependency alongside your server API. Keep the AtlasFactions classes out of the addon JAR.

```groovy
dependencies {
    compileOnly files('libs/AtlasFactions.jar')
}
```

Declare `depend: [Factions]` in your addon's `plugin.yml`. The plugin name is `Factions` on both distributions. For an optional integration use `softdepend: [Factions]` and load the integration class only if Bukkit reports that Factions is enabled.

Call this helper from a player command on the correct server thread after both plugins have enabled.

```java
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import org.bukkit.entity.Player;

public final class FactionLabel {
    public static String forPlayer(Player player) {
        FPlayer member = FPlayers.getInstance().getByPlayer(player);
        if (member == null || !member.hasFaction()) return "Unaffiliated";
        return member.getFaction().getTag();
    }
}
```

Treat manager results as live state. Copy only the scalar values you need before handing work to another thread. Follow the [thread ownership rules](threading.md), including entity and region ownership on Folia.

## Render relation-colored public chat

A Bukkit chat plugin can take responsibility for individual public messages through
`com.massivecraft.factions.spi.RelationChatRenderer`. Compile against a build containing that
interface. Register a provider on the server thread after Atlas enables. Unregister the same
instance on pause or disable.

```java
RelationChatRenderer renderer = this::offerPublicLine;
getServer().getServicesManager().register(RelationChatRenderer.class, renderer, this, ServicePriority.Normal);
// During shutdown or pause
getServer().getServicesManager().unregister(RelationChatRenderer.class, renderer);
```

In this example `pending` is a concurrent map keyed by event identity. The plugin's later delivery
listener removes entries for both cancelled and accepted events. Its own routing policy decides which
public messages it can handle.

```java
private boolean offerPublicLine(AsyncPlayerChatEvent event, Function<Player, String> formatForViewer) {
    if (!canRender(event)) return false;
    pending.put(event, formatForViewer);
    return true;
}
```

- Atlas handles private channels and warp password entry first. The hook runs on the chat event
  thread at HIGHEST when Atlas owns enabled, relation-colored public tags. Keep the offer fast.
  Leave the audience, cancellation state and message unchanged during the offer.
- Bukkit selects one provider by service priority. A missing provider, a declined offer or an
  exception during the offer leaves normal delivery with Atlas. Unregistering restores the next
  provider. A declined offer does not cascade to lower-priority plugins.
- A true return asks Atlas to set the console format and leave player delivery to the provider.
  Handle only the final permitted recipients. Transfer them out of vanilla delivery exactly once
  before MONITOR and respect cancellations. Never substitute the server's online player list.
- Resolve `formatForViewer.apply(viewer)` on the server thread while Atlas is enabled. The result
  is the Bukkit format for that viewer, including their relation color and configured tag position.
  The two arguments are the display name and the message. Treat player text as literal values.
  Release the callback after this line. An accepted message is the provider's responsibility.

## Observe a join attempt

The Bukkit event `FPlayerJoinEvent` is cancellable. It can fire before membership changes. A listener can observe attempts without changing their outcome. Register an instance using `getServer().getPluginManager().registerEvents(new JoinCounter(), this)` in your plugin's `onEnable()`.

```java
import com.massivecraft.factions.event.FPlayerJoinEvent;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class JoinCounter implements Listener {
    private final AtomicLong attempts = new AtomicLong();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJoin(FPlayerJoinEvent event) {
        if (event.getReason() == FPlayerJoinEvent.PlayerJoinReason.COMMAND) {
            attempts.incrementAndGet();
        }
    }

    public long getAttempts() {
        return attempts.get();
    }
}
```

The command reason also covers alternate-account joins. For external notifications about membership changes, subscribe to `MEMBER_JOINED` and `MEMBER_LEFT`. The event classes are outside the [locked manager signatures](core-api.md#supported-contract). Recheck listeners when upgrading.
