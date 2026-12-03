package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.menu.menus.FlyParticleMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdParticle extends FCommand {


    public CmdParticle() {
        super();

        addAlias("particle");
        addAlias("particles");

        this.requirements = new CommandRequirements.Builder(Permission.PARTICLES)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFly().isParticlesEnabled()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new FlyParticleMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_PARTICLE_DESCRIPTION;
    }
}
