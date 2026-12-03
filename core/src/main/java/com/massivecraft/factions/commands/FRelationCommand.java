package com.massivecraft.factions.commands;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.event.FactionRelationEvent;
import com.massivecraft.factions.event.FactionRelationWishEvent;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;

public abstract class FRelationCommand extends FCommand {

    public Relation targetRelation;

    public FRelationCommand() {
        super();
        this.requiredArgs.add("faction tag");

        this.requirements = new CommandRequirements.Builder(Permission.RELATION)
                .withRole(Role.MODERATOR)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        Faction them = context.argAsFaction(0);
        if (them == null) {
            return;
        }

        if (!them.isNormal()) {
            TL.COMMAND_RELATIONS_ALLTHENOPE.send(context.player);
            return;
        }

        if (them == context.faction) {
            TL.COMMAND_RELATIONS_MORENOPE.send(context.player);
            return;
        }

        if (context.faction.getRelationWish(them) == targetRelation) {
            TL.COMMAND_RELATIONS_ALREADYINRELATIONSHIP.send(context.player, new Refactor("<faction>", them.getTag()));
            return;
        }

        if (hasMaxRelations(context.faction, them, targetRelation)) {
            // We message them down there with the count.
            return;
        }
        Relation oldRelation = context.faction.getRelationTo(them, true);
        FactionRelationWishEvent wishEvent = new FactionRelationWishEvent(context.fPlayer, context.faction, them, oldRelation, targetRelation);
        Bukkit.getPluginManager().callEvent(wishEvent);
        if (wishEvent.isCancelled()) {
            return;
        }

        // try to set the new relation
        context.faction.setRelationWish(them, targetRelation);
        Relation currentRelation = context.faction.getRelationTo(them, true);
        ChatColor currentRelationColor = currentRelation.getColor();

        // if the relation change was successful
        if (targetRelation.value == currentRelation.value) {
            // trigger the faction relation event
            FactionRelationEvent relationEvent = new FactionRelationEvent(context.faction, them, oldRelation, currentRelation);
            Bukkit.getServer().getPluginManager().callEvent(relationEvent);

            TL.COMMAND_RELATIONS_MUTUAL.send(them, new Refactor("<relation>", currentRelationColor + targetRelation.getTranslation()), new Refactor("<faction>", currentRelationColor + context.faction.getTag()));
            TL.COMMAND_RELATIONS_MUTUAL.send(context.faction, new Refactor("<relation>", currentRelationColor + targetRelation.getTranslation()), new Refactor("<faction>", currentRelationColor + them.getTag()));
        } else {
            // inform the other faction of your request
            TL.COMMAND_RELATIONS_PROPOSAL_1.send(them, new Refactor("<faction>", currentRelationColor + context.faction.getTag()), new Refactor("<relation>", targetRelation.getColor() + targetRelation.getTranslation()));
            TL.COMMAND_RELATIONS_PROPOSAL_2.send(them, new Refactor("<command>", Conf.baseCommandAliases.get(0)), new Refactor("<relation>", targetRelation.nicename), new Refactor("<faction>", context.faction.getTag()));
            TL.COMMAND_RELATIONS_PROPOSAL_SENT.send(context.faction, new Refactor("<faction>", currentRelationColor + them.getTag()), new Refactor("<relation>", targetRelation.getColor() + targetRelation.nicename));
        }
    }

    private boolean hasMaxRelations(Faction us, Faction them, Relation targetRelation) {
        FactionSettings settings = AtlasConfig.getInstance().getFaction();
        int max = settings.getMaxRelations(targetRelation);

        if (settings.isMaxRelationsEnabled()) {
            if (max != -1) {
                if (us.getRelationCount(targetRelation) >= max) {
                    TL.COMMAND_RELATIONS_EXCEEDS_ME.send(us, new Refactor("<max>", max), new Refactor("<relation>", targetRelation.getPluralTranslation()));
                    return true;
                }
                if (them.getRelationCount(targetRelation) >= max) {
                    TL.COMMAND_RELATIONS_EXCEEDS_THEY.send(them, new Refactor("<max>", max), new Refactor("<relation>", targetRelation.getPluralTranslation()));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RELATIONS_DESCRIPTION;
    }
}
