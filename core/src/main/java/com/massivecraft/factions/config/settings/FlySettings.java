package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.adapter.ParticleAdapter;
import com.massivecraft.factions.elapsed.objects.FlyParticle;
import lombok.Getter;

import java.util.Collections;
import java.util.Set;

@Getter
public final class FlySettings {

    @ConfigValue(value = "fly-settings.warm-up", file = "menus.yml")
    private long warmup = 0L;

    @ConfigValue(value = "fly-settings.damage-cooldown", file = "menus.yml")
    private int damageCooldownSeconds = 10;

    @ConfigValue("fly-falldamage-cooldown")
    private int fallDamageCooldownSeconds = 3;

    @ConfigValue(value = "fly-settings.enabled", file = "menus.yml")
    private boolean enabled = true;

    @ConfigValue(value = "commands.fly-particles", file = "factions.yml")
    private boolean particlesEnabled = true;

    @ConfigValue(
            value = "fly-settings.particle-menu.particles",
            file = "menus.yml",
            adapter = ParticleAdapter.class,
            writeDefault = false
    )
    private Set<FlyParticle> particles = Collections.emptySet();
}
