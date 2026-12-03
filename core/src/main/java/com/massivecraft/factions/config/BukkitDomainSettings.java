package com.massivecraft.factions.config;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.spi.DomainSettings;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.tag.TagResolver;
import org.bukkit.ChatColor;

import java.util.Map;

public final class BukkitDomainSettings implements DomainSettings.Provider {

    @Override
    public String rolePrefix(Role role) {
        switch (role) {
            case LEADER:
                return Conf.prefixLeader;
            case COLEADER:
                return Conf.prefixCoLeader;
            case MODERATOR:
                return Conf.prefixMod;
            case NORMAL:
                return Conf.prefixNormal;
            case RECRUIT:
                return Conf.prefixRecruit;
            default:
                return "";
        }
    }

    @Override
    public Map<PermissableAction, Access> defaultActions(Permissable permissable) {
        if (permissable instanceof Role) return roleDefaults((Role) permissable);
        if (permissable instanceof Relation) return relationDefaults((Relation) permissable);
        return null;
    }

    @Override
    public ChatColor relationColor(Relation relation) {
        switch (relation) {
            case MEMBER:
                return Conf.colorMember;
            case ALLY:
                return Conf.colorAlly;
            case TRUCE:
                return Conf.colorTruce;
            case NEUTRAL:
                return Conf.colorNeutral;
            case ENEMY:
            default:
                return Conf.colorEnemy;
        }
    }

    @Override
    public boolean denyBuild(Relation relation, boolean online) {
        if (relation == Relation.MEMBER) return false;

        switch (relation) {
            case ENEMY:
                return online ? Conf.territoryEnemyDenyBuild : Conf.territoryEnemyDenyBuildWhenOffline;
            case ALLY:
                return online ? Conf.territoryAllyDenyBuild : Conf.territoryAllyDenyBuildWhenOffline;
            case TRUCE:
                return online ? Conf.territoryTruceDenyBuild : Conf.territoryTruceDenyBuildWhenOffline;
            default:
                return online ? Conf.territoryDenyBuild : Conf.territoryDenyBuildWhenOffline;
        }
    }

    @Override
    public boolean painBuild(Relation relation, boolean online) {
        if (relation == Relation.MEMBER) return false;

        switch (relation) {
            case ENEMY:
                return online ? Conf.territoryEnemyPainBuild : Conf.territoryEnemyPainBuildWhenOffline;
            case ALLY:
                return online ? Conf.territoryAllyPainBuild : Conf.territoryAllyPainBuildWhenOffline;
            case TRUCE:
                return online ? Conf.territoryTrucePainBuild : Conf.territoryTrucePainBuildWhenOffline;
            default:
                return online ? Conf.territoryPainBuild : Conf.territoryPainBuildWhenOffline;
        }
    }

    @Override
    public boolean denyUsage(Relation relation) {
        switch (relation) {
            case MEMBER:
                return false;
            case ENEMY:
                return Conf.territoryEnemyDenyUseage;
            case ALLY:
                return Conf.territoryAllyDenyUseage;
            case TRUCE:
                return Conf.territoryTruceDenyUseage;
            default:
                return Conf.territoryDenyUseage;
        }
    }

    @Override
    public String relationContext(String value, FPlayer fPlayer) {
        String result = TagResolver.parsePlain(fPlayer, value);
        return TagResolver.parsePlain(fPlayer.getFaction(), result);
    }

    private Map<PermissableAction, Access> roleDefaults(Role role) {
        switch (role) {
            case LEADER:
                return Conf.defaultPermsLeader;
            case COLEADER:
                return Conf.defaultPermsColeader;
            case MODERATOR:
                return Conf.defaultPermsModerator;
            case NORMAL:
                return Conf.defaultPermsMember;
            case RECRUIT:
                return Conf.defaultPermsRecruit;
            default:
                return null;
        }
    }

    private Map<PermissableAction, Access> relationDefaults(Relation relation) {
        switch (relation) {
            case ALLY:
                return Conf.defaultPermsAlly;
            case TRUCE:
                return Conf.defaultPermsTruce;
            default:
                return null;
        }
    }
}
