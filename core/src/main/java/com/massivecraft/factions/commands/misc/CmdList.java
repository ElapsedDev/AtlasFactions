package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.tag.TagResolver;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class CmdList extends FCommand {

    private String[] defaults = new String[3];

    public CmdList() {
        super();
        addAlias("list");
        addAlias("ls");

        // default values in case user has old config
        defaults[0] = "&e&m----------&r&e[ &2Faction List &9{pagenumber}&e/&9{pagecount} &e]&m----------";
        defaults[1] = "<i>Factionless<i> {factionless} online";
        defaults[2] = "<a>{faction} <i>{online} / {members} online, "
                + "<a>Land / Power / Maxpower: <i>{chunks}/{power}/{maxPower}";

        //this.requiredArgs.add("");
        this.optionalArgs.put("page", "1");

        this.requirements = new CommandRequirements.Builder(Permission.LIST)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        ArrayList<Faction> factionList = Factions.getInstance().getAllFactions();
        factionList.remove(Factions.getInstance().getWilderness());
        factionList.remove(Factions.getInstance().getSafeZone());
        factionList.remove(Factions.getInstance().getWarZone());

        // remove exempt factions
        FPlayer fPlayer = context.fPlayer;
        Player player = fPlayer == null ? null : fPlayer.getPlayer();
        if (player != null && !player.hasPermission("factions.show.bypassexempt")) {
            List<String> exemptFactions = AtlasConfig.getInstance().getFaction().getShowExempt();
            Iterator<Faction> factionIterator = factionList.iterator();

            while (factionIterator.hasNext()) {
                Faction next = factionIterator.next();
                if (exemptFactions.contains(next.getTag()))
                    factionIterator.remove();
            }
        }

        // Sort by total followers first
        Collections.sort(factionList, new Comparator<Faction>() {
            @Override
            public int compare(Faction f1, Faction f2) {
                int f1Size = f1.getFPlayers().size();
                int f2Size = f2.getFPlayers().size();
                if (f1Size < f2Size) {
                    return 1;
                } else if (f1Size > f2Size) {
                    return -1;
                }
                return 0;
            }
        });

        // Then sort by how many members are online now
        Collections.sort(factionList, new Comparator<Faction>() {
            @Override
            public int compare(Faction f1, Faction f2) {
                int f1Size = f1.getFPlayersWhereOnline(true).size();
                int f2Size = f2.getFPlayersWhereOnline(true).size();
                if (f1Size < f2Size) {
                    return 1;
                } else if (f1Size > f2Size) {
                    return -1;
                }
                return 0;
            }
        });

        ArrayList<String> lines = new ArrayList<>();

        factionList.add(0, Factions.getInstance().getWilderness());

        final int pageheight = 9;
        int pagenumber = context.argAsInt(0, 1);
        int pagecount = (factionList.size() / pageheight) + 1;
        if (pagenumber > pagecount) {
            pagenumber = pagecount;
        } else if (pagenumber < 1) {
            pagenumber = 1;
        }
        int start = (pagenumber - 1) * pageheight;
        int end = start + pageheight;
        if (end > factionList.size()) {
            end = factionList.size();
        }


        String header = AtlasConfig.getInstance().getFaction().getListHeader();
        header = header.replace("{pagenumber}", String.valueOf(pagenumber))
                .replace("{pagecount}", String.valueOf(pagecount));
        lines.add(FactionsPlugin.getInstance().getTextUtil().parse(header));

        boolean antiTracker = AtlasConfig.getInstance().getFaction().isAntiTracker();
        List<String> antiTrackerPlaceholders = AtlasConfig.getInstance().getFaction().getAntiTrackerPlaceholders();

        for (Faction faction : factionList.subList(start, end)) {

            if (faction.isWilderness()) {
                String factionless = AtlasConfig.getInstance().getFaction().getListFactionless();
                lines.add(FactionsPlugin.getInstance().getTextUtil().parse(
                        TagResolver.parsePlain(faction, factionless)
                ));
                continue;
            }

            String raw = AtlasConfig.getInstance().getFaction().getListEntry();

            if (antiTracker && !faction.getId().equals(context.faction.getId())) {
                for (String placeholder : antiTrackerPlaceholders) {
                    raw.replace(placeholder, "???");
                }
            }

            lines.add(FactionsPlugin.getInstance().getTextUtil().parse(
                    TagResolver.parsePlain(faction, context.fPlayer, raw)
            ));
        }
        TL.message(context.player, lines);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_LIST_DESCRIPTION;
    }
}
