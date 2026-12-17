package com.massivecraft.factions.commands;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.relation.Relation;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;

/** Resolve the player's territory once per command or menu refresh. */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class CommandRestrictions {

    private static final CommandRestrictions NONE = new CommandRestrictions(false, Collections.emptySet(), null);

    private final boolean permanent;
    private final Set<String> territory;
    private final TL territoryMessage;

    public static CommandRestrictions forPlayer(Player player, FPlayer member) {
        if (member.isAdminBypassing()) return NONE;
        boolean permanent = !Conf.permanentFactionMemberDenyCommands.isEmpty()
                && member.hasFaction() && member.getFaction().isPermanent();
        if (Conf.wildernessDenyCommands.isEmpty() && Conf.warzoneDenyCommands.isEmpty()
                && Conf.territoryAllyDenyCommands.isEmpty() && Conf.territoryNeutralDenyCommands.isEmpty()
                && Conf.territoryEnemyDenyCommands.isEmpty() && !permanent) return NONE;

        Faction at = Board.getInstance().getFactionAt(new FLocation(player.getLocation()));
        if (at.isWilderness()) {
            return new CommandRestrictions(permanent, Conf.wildernessDenyCommands, TL.PLAYER_COMMAND_WILDERNESS);
        }
        if (at.isWarZone()) {
            return new CommandRestrictions(permanent, Conf.warzoneDenyCommands, TL.PLAYER_COMMAND_WARZONE);
        }
        if (at.isNormal()) {
            Relation relation = at.getRelationTo(member);
            if (relation.isAlly()) {
                return new CommandRestrictions(permanent, Conf.territoryAllyDenyCommands, TL.PLAYER_COMMAND_ALLY);
            }
            if (relation.isNeutral()) {
                return new CommandRestrictions(permanent, Conf.territoryNeutralDenyCommands, TL.PLAYER_COMMAND_NEUTRAL);
            }
            if (relation.isEnemy()) {
                return new CommandRestrictions(permanent, Conf.territoryEnemyDenyCommands, TL.PLAYER_COMMAND_ENEMY);
            }
        }
        return permanent ? new CommandRestrictions(true, Collections.emptySet(), null) : NONE;
    }

    public TL denial(String command) {
        String shortCommand = command.startsWith("/") ? command.substring(1) : command;
        if (permanent && matches(shortCommand, Conf.permanentFactionMemberDenyCommands)) {
            return TL.PLAYER_COMMAND_PERMANENT;
        }
        return matches(shortCommand, territory) ? territoryMessage : null;
    }

    private static boolean matches(String command, Set<String> prefixes) {
        for (String prefix : prefixes) {
            if (prefix == null) continue;
            int start = prefix.startsWith("/") ? 1 : 0;
            if (command.regionMatches(true, 0, prefix, start, prefix.length() - start)) return true;
        }
        return false;
    }
}
