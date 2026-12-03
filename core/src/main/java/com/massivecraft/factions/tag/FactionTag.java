package com.massivecraft.factions.tag;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.util.Times;
import lombok.Getter;

import java.util.function.BiFunction;

enum FactionTag implements Tag {

    SHIELD("{shield}", (faction, viewer) -> faction.isShieldActive() ? "&aEnabled" : "&cDisabled"),
    STRIKES("{strikes}", (faction, viewer) -> String.valueOf(faction.getStrikes().size())),
    HOME_X("{x}", (faction, viewer) -> homeValue(faction, HomeValue.X)),
    HOME_Y("{y}", (faction, viewer) -> homeValue(faction, HomeValue.Y)),
    HOME_Z("{z}", (faction, viewer) -> homeValue(faction, HomeValue.Z)),
    CHUNKS("{chunks}", (faction, viewer) -> String.valueOf(faction.getLandRounded())),
    WARPS("{warps}", (faction, viewer) -> String.valueOf(faction.getWarps().size())),
    HEADER("{header}", (faction, viewer) -> FactionsPlugin.getInstance()
            .getTextUtil()
            .titleize(relationTag(faction, viewer))),
    POWER("{power}", (faction, viewer) -> String.valueOf(faction.getPowerRounded())),
    MAX_POWER("{maxPower}", (faction, viewer) -> String.valueOf(faction.getPowerMaxRounded())),
    POWER_BOOST("{power-boost}", (faction, viewer) -> {
        double powerBoost = faction.getPowerBoost();
        if (powerBoost == 0.0) {
            return "";
        }
        return (powerBoost > 0.0 ? TL.COMMAND_SHOW_BONUS : TL.COMMAND_SHOW_PENALTY).toString()
                + powerBoost + ")";
    }),
    LEADER("{leader}", (faction, viewer) -> {
        FPlayer leader = faction.getFPlayerAdmin();
        if (leader == null) {
            return "Server";
        }
        String name = leader.getName();
        return name.substring(0, Math.min(name.length(), 13));
    }),
    JOINING("{joining}", (faction, viewer) -> faction.getOpen()
            ? TL.COMMAND_SHOW_UNINVITED.toString()
            : TL.COMMAND_SHOW_INVITATION.toString()),
    FACTION("{faction}", (faction, viewer) -> {
        if (viewer == null) {
            return faction.getTag();
        }
        return faction.isWilderness() ? TL.GENERIC_FACTIONLESS.toString() : faction.getTag(viewer);
    }),
    FACTION_RELATION_COLOR("{faction-relation-color}", (faction, viewer) -> viewer == null
            ? ""
            : viewer.getColorTo(faction).toString()),
    HOME_WORLD("{world}", (faction, viewer) -> homeValue(faction, HomeValue.WORLD)),
    RAIDABLE("{raidable}", (faction, viewer) -> {
        boolean enabled = AtlasConfig.getInstance().getFaction().isRaidable();
        boolean raidable = enabled && faction.getLandRounded() >= faction.getPowerRounded();
        String value = raidable ? TL.RAIDABLE_TRUE.toString() : TL.RAIDABLE_FALSE.toString();

        if (enabled && AtlasConfig.getInstance().getFaction().isDtr()) {
            int deaths = raidable || Conf.powerPerDeath <= 0.0
                    ? 0
                    : (int) Math.ceil((faction.getPowerRounded() - faction.getLandRounded()) / Conf.powerPerDeath);
            value += ' ' + TL.COMMAND_SHOW_DEATHS_TIL_RAIDABLE.toString(new Refactor("<value>", deaths));
        }
        return value;
    }),
    PEACEFUL("{peaceful}", (faction, viewer) -> String.valueOf(faction.isPeaceful())),
    PERMANENT("permanent", (faction, viewer) -> faction.isPermanent() ? "permanent" : "{notPermanent}"),
    DESCRIPTION("{description}", (faction, viewer) -> faction.getDescription()),
    CREATE_DATE("{create-date}", (faction, viewer) -> Times.getDurationBreakdown(
            System.currentTimeMillis() - faction.getFoundedDate()
    )),
    BANK_BALANCE("{faction-balance}", (faction, viewer) -> faction.getBalance() == 0
            ? TL.ECON_OFF.toString(new Refactor("<value>", "balance"))
            : TL.ECON_FORMAT.toString().format(String.valueOf(faction.getBalance()))),
    ALLIES_COUNT("{allies}", (faction, viewer) -> String.valueOf(faction.getRelationCount(Relation.ALLY))),
    ENEMIES_COUNT("{enemies}", (faction, viewer) -> String.valueOf(faction.getRelationCount(Relation.ENEMY))),
    TRUCES_COUNT("{truces}", (faction, viewer) -> String.valueOf(faction.getRelationCount(Relation.TRUCE))),
    ONLINE_COUNT("{online}", (faction, viewer) -> viewer != null && viewer.isOnline()
            ? String.valueOf(faction.getFPlayersWhereOnline(true, viewer).size())
            : String.valueOf(faction.getFPlayersWhereOnline(true).size())),
    OFFLINE_COUNT("{offline}", (faction, viewer) -> String.valueOf(
            faction.getFPlayers().size() - faction.getOnlinePlayers().size()
    )),
    FACTION_SIZE("{members}", (faction, viewer) -> String.valueOf(faction.getFPlayers().size())),
    FACTION_KILLS("{faction-kills}", (faction, viewer) -> String.valueOf(faction.getKills())),
    FACTION_DEATHS("{faction-deaths}", (faction, viewer) -> String.valueOf(faction.getDeaths())),
    FACTION_BANCOUNT("{faction-bancount}", (faction, viewer) -> String.valueOf(faction.getBannedPlayers().size()));

    private static final FactionTag[] VALUES = values();

    @Getter
    private final String tag;
    private final BiFunction<Faction, FPlayer, String> resolver;

    FactionTag(String tag, BiFunction<Faction, FPlayer, String> resolver) {
        this.tag = tag;
        this.resolver = resolver;
    }

    static String parse(String text, Faction faction, FPlayer viewer) {
        if (text == null) {
            return null;
        }
        if (faction == null) {
            return containsAny(text) ? null : text;
        }
        for (FactionTag tag : VALUES) {
            text = tag.replace(text, faction, viewer);
            if (text == null) {
                return null;
            }
        }
        return text;
    }

    static boolean containsHeader(String text) {
        return HEADER.foundInString(text);
    }

    private String replace(String text, Faction faction, FPlayer viewer) {
        if (!foundInString(text)) {
            return text;
        }
        String result = resolver.apply(faction, viewer);
        return result == null ? null : text.replace(tag, result);
    }

    private static boolean containsAny(String text) {
        for (FactionTag tag : VALUES) {
            if (tag.foundInString(text)) {
                return true;
            }
        }
        return false;
    }

    private static String relationTag(Faction faction, FPlayer viewer) {
        return viewer == null ? faction.getTag() : faction.getTag(viewer);
    }

    private static String homeValue(Faction faction, HomeValue value) {
        if (!faction.hasHome()) {
            return TagResolver.isMinimalShow() ? null : "{ig}";
        }

        switch (value) {
            case X:
                return String.valueOf(faction.getHome().getBlockX());
            case Y:
                return String.valueOf(faction.getHome().getBlockY());
            case Z:
                return String.valueOf(faction.getHome().getBlockZ());
            case WORLD:
                return faction.getHome().getWorld().getName();
            default:
                throw new IllegalStateException("Unsupported home value " + value);
        }
    }

    private enum HomeValue {
        X,
        Y,
        Z,
        WORLD
    }
}
