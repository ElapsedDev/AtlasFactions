package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.elapsed.objects.FlyParticle;
import com.massivecraft.factions.item.ItemKey;
import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class ParticleAdapter implements ConfigAdapter {

    @Override
    public Object read(
            FactionsPlugin plugin,
            FileConfiguration config,
            Field field,
            String path,
            Object defaultValue
    ) {
        Set<FlyParticle> particles = new LinkedHashSet<>();
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section == null) return Collections.emptySet();

        for (String key : section.getKeys(false)) {
            String particlePath = path + '.' + key;

            try {
                String[] color = config.getString(particlePath + ".color", "255:255:255").split(":", 3);
                if (color.length != 3) throw new IllegalArgumentException("Color must use red:green:blue.");

                particles.add(new FlyParticle(
                        ItemKey.of(particlePath),
                        Color.fromRGB(
                                Integer.parseInt(color[0]),
                                Integer.parseInt(color[1]),
                                Integer.parseInt(color[2])
                        )
                ));
            } catch (RuntimeException exception) {
                warn(plugin, particlePath, exception);
            }
        }

        return Collections.unmodifiableSet(particles);
    }

    private void warn(FactionsPlugin plugin, String path, RuntimeException exception) {
        String reason = exception.getMessage() == null ? "unsupported value" : exception.getMessage();
        plugin.getLogger().warning("Ignoring invalid configuration at " + path + ": " + reason);
    }
}
