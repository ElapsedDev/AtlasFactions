package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.elapsed.objects.ItemValue;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.tag.TagResolver;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.*;

public class CmdPTop extends FCommand {

    private NumberFormat numberFormat;
    private DecimalFormat decimalFormat;

    public CmdPTop() {
        super();

        this.decimalFormat = new DecimalFormat(TL.ECON_FORMAT.toString());
        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("ptop");

        this.requirements = new CommandRequirements.Builder(Permission.FTOP)
                .noErrorOnManyArgs()
                .build();

        FactionsPlugin.getInstance().getTaskScheduler().runGlobalRepeating(
                "potential-faction-top-ranking",
                20L,
                20L * 2L,
                () -> {
                    FactionTopSettings settings = AtlasConfig.getInstance().getFactionTop();

                    LinkedList<FactionValue> factionValues = sort(ValueData.snapshot());

                    if (settings.isBroadcastChanges()) {
                        for (int i = 0; i < settings.getBroadcastPlaces(); i++) {

                            if (ValueData.size() < i + 1 || factionValues.size() < i + 1) continue;

                            FactionValue newCalc = new LinkedList<>(factionValues).get(i);
                            FactionValue oldCalc = new LinkedList<>(sort(ValueData.snapshot())).get(i);

                            if (newCalc == null || oldCalc == null) continue;

                            if (newCalc.calculatePotential() > oldCalc.calculatePotential()) {
                                TL.broadcast(settings.getBroadcastEntry(),
                                        new Refactor("<position>", i + 1),
                                        new Refactor("<new-faction>", newCalc.getTag()),
                                        new Refactor("<old-faction>", oldCalc.getTag()),
                                        new Refactor("<value>", numberFormat.format(newCalc.calculatePotential() - oldCalc.calculatePotential())));
                            }
                        }
                    }

                });

    }

    @Override
    public void perform(CommandContext context) {

        FactionTopSettings settings = AtlasConfig.getInstance().getFactionTop();

        int page = context.argAsInt(0, 0);

        int entries = settings.getEntries();
        MenuPage pages = MathUtility.getPageNumber(ValueData.size(), page, entries);

        TL.message(context.sender, settings.getHeader());

        int position = pages.getStart() + 1;

        for (FactionValue data : sort(ValueData.snapshot()).subList(pages.getStart(), pages.getEnd())) {

            Faction faction = Factions.getInstance().getFactionById(data.getId());

            if (faction == null) {
                ValueData.remove(data.getId());
                continue;
            }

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

            tooltip = AdvancedMessage.legacyStringList(tooltip,
                    new Refactor("<position>", position),
                    new Refactor("<faction>", faction.getTag(context.fPlayer)),
                    new Refactor("<value>", numberFormat.format(data.calculatePotential())),
                    new Refactor("<value-percentage>", decimalFormat.format(data.getDifferencePercent())),
                    new Refactor("<value-overview>", decimalFormat.format(data.getDifferenceValue())));

            tooltip = TagResolver.parsePlain(faction, tooltip);

            AtlasMessage fancyMessage = new AtlasMessage(AdvancedMessage.legacyString(settings.getEntry(),
                    new Refactor("<position>", position),
                    new Refactor("<faction>", faction.getTag(context.fPlayer)),
                    new Refactor("<value>", numberFormat.format(data.calculatePotential())),
                    new Refactor("<value-percentage>", decimalFormat.format(data.getDifferencePercent())),
                    new Refactor("<value-overview>", decimalFormat.format(data.getDifferenceValue()))))
                    .tooltip(tooltip);

            context.sendMessage(fancyMessage);
            position++;
        }

        if (ValueData.isEmpty()) {
            TL.message(context.sender, settings.getEmpty());
        }

        TL.message(context.sender, settings.getFooter());
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_FTOP_DESCRIPTION;
    }

    public static LinkedList<FactionValue> sort(Map<String, FactionValue> data) {

        List<Map.Entry<String, FactionValue>> list = new LinkedList<>(data.entrySet());

        list.sort(((o1, o2) -> Long.compare(o2.getValue().calculatePotential(), o1.getValue().calculatePotential())));

        Map<String, FactionValue> sortedMap = new LinkedHashMap<>();

        for (Map.Entry<String, FactionValue> entry : list) {
            sortedMap.put(entry.getKey(), entry.getValue());
        }

        return new LinkedList<>(sortedMap.values());
    }

}
