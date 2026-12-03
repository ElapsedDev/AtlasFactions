package com.massivecraft.factions.tag;

import com.massivecraft.factions.Factions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.relation.Relation;
import lombok.Getter;
import org.bukkit.Bukkit;

import java.util.function.Supplier;

enum GeneralTag implements Tag {

    MAX_WARPS("{max-warps}", () -> String.valueOf(AtlasConfig.getInstance().getMenu().getMaxWarps())),
    MAX_ALLIES("{max-allies}", () -> getRelationLimit(Relation.ALLY)),
    MAX_ENEMIES("{max-enemies}", () -> getRelationLimit(Relation.ENEMY)),
    MAX_TRUCES("{max-truces}", () -> getRelationLimit(Relation.TRUCE)),
    FACTIONLESS("{factionless}", () -> String.valueOf(
            Factions.getInstance().getWilderness().getFPlayersWhereOnline(true).size()
    )),
    TOTAL_ONLINE("{total-online}", () -> String.valueOf(Bukkit.getOnlinePlayers().size()));

    private static final GeneralTag[] VALUES = values();

    @Getter
    private final String tag;
    private final Supplier<String> resolver;

    GeneralTag(String tag, Supplier<String> resolver) {
        this.tag = tag;
        this.resolver = resolver;
    }

    static String parse(String text) {
        if (text == null) {
            return null;
        }
        for (GeneralTag tag : VALUES) {
            text = tag.replace(text);
            if (text == null) {
                return null;
            }
        }
        return text;
    }

    private String replace(String text) {
        if (!foundInString(text)) {
            return text;
        }
        String result = resolver.get();
        return result == null ? null : text.replace(tag, result);
    }

    private static String getRelationLimit(Relation relation) {
        FactionSettings settings = AtlasConfig.getInstance().getFaction();

        if (settings.isMaxRelationsEnabled()) {
            return String.valueOf(settings.getMaxRelations(relation));
        }
        return TL.GENERIC_INFINITY.toString();
    }
}
