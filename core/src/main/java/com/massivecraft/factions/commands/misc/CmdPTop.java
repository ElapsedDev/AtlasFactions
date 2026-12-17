package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.elapsed.objects.ItemValue;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.tag.TagResolver;
import com.massivecraft.factions.util.MathUtility;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CmdPTop extends FCommand {

    private final NumberFormat numberFormat;
    private final DecimalFormat decimalFormat;

    public CmdPTop() {
        super();

        this.decimalFormat = new DecimalFormat(TL.ECON_FORMAT.toString());
        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("ptop");

        this.requirements = new CommandRequirements.Builder(Permission.FTOP)
                .noErrorOnManyArgs()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FactionTopSettings settings = AtlasConfig.getInstance().getFactionTop();

        int page = context.argAsInt(0, 0);

        int entries = settings.getEntries();
        List<FactionRanking.Entry> ranked = FactionRanking.entries(true);
        MenuPage pages = MathUtility.getPageNumber(ranked.size(), page, entries);

        TL.message(context.sender, settings.getHeader());
        if (context.faction != null && context.faction.isNormal()) {
            FactionValue own = ValueData.get(context.faction.getId());
            if (own == null || own.getLastCheckTimeStamp() <= 0) TL.COMMAND_FTOP_UNRANKED.send(context.sender);
        }

        int position = pages.getStart() + 1;

        for (FactionRanking.Entry row : ranked.subList(pages.getStart(), pages.getEnd())) {
            FactionValue data = row.getValue();

            Faction faction = Factions.getInstance().getFactionById(data.getId());

            if (faction == null || faction.isSystemFaction()) continue;

            List<String> tooltip = settings.getTooltip();

            for (Map.Entry<EntityType, Double> spawnerValues : settings.getSpawnerValues().entrySet()) {
                tooltip = AdvancedMessage.legacyStringList(tooltip,
                        new Refactor("<" + spawnerValues.getKey().name() + ">", data.getSpawnerCount().getOrDefault(spawnerValues.getKey(), 0)),
                        new Refactor("<" + spawnerValues.getKey().name() + "-value>", numberFormat.format(data.getSpawnerValue(spawnerValues.getKey(), true))));
            }

            for (Map.Entry<Material, Double> blocks : settings.getBlockValues().entrySet()) {
                tooltip = AdvancedMessage.legacyStringList(tooltip,
                        new Refactor("<" + blocks.getKey().name() + ">", data.getBlockValue().getOrDefault(blocks.getKey().name(), 0)),
                        new Refactor("<" + blocks.getKey().name() + "-value>", numberFormat.format(data.getBlockValue(blocks.getKey()))));
            }

            for (Map.Entry<String, ItemValue> items : settings.getItemValues().entrySet()) {
                tooltip = AdvancedMessage.legacyStringList(tooltip,
                        new Refactor("<" + items.getValue().getId() + ">", data.getItemValue().getOrDefault(items.getValue().getSerialize(), 0)),
                        new Refactor("<" + items.getValue().getId() + "-value>", numberFormat.format(data.getItemValue(items.getValue().getSerialize()))));
            }

            String potentialValue = numberFormat.format(row.getScore());
            tooltip = AdvancedMessage.legacyStringList(tooltip,
                    new Refactor("<position>", position),
                    new Refactor("<faction>", faction.getTag(context.fPlayer)),
                    new Refactor("<value>", numberFormat.format(FactionRanking.score(data, false))),
                    new Refactor("<potential-value>", potentialValue),
                    new Refactor("<value-percentage>", decimalFormat.format(data.getDifferencePercent())),
                    new Refactor("<value-overview>", decimalFormat.format(data.getDifferenceValue())));

            tooltip = TagResolver.parsePlain(faction, tooltip);

            String template = settings.getEntry() + FactionRanking.status(data);
            AtlasMessage fancyMessage = new AtlasMessage(AdvancedMessage.legacyString(template,
                    new Refactor("<position>", position),
                    new Refactor("<faction>", faction.getTag(context.fPlayer)),
                    new Refactor("<value>", potentialValue),
                    new Refactor("<potential-value>", potentialValue),
                    new Refactor("<value-percentage>", decimalFormat.format(data.getDifferencePercent())),
                    new Refactor("<value-overview>", decimalFormat.format(data.getDifferenceValue()))))
                    .tooltip(tooltip);

            context.sendMessage(fancyMessage);
            position++;
        }

        if (ranked.isEmpty()) {
            TL.message(context.sender, settings.getEmpty());
        }

        TL.message(context.sender, settings.getFooter());
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_FTOP_DESCRIPTION;
    }

    public static LinkedList<FactionValue> sort(Map<String, FactionValue> data) {
        return FactionRanking.sort(data, true);
    }
}
