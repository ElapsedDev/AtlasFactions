package com.massivecraft.factions.commands;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import java.util.ArrayList;
import java.util.List;


public class CmdHelp extends FCommand {

    public ArrayList<ArrayList<String>> helpPages;

    public CmdHelp() {
        super();
        addAlias("help");
        addAlias("h");
        addAlias("?");

        //this.requiredArgs.add("");
        this.optionalArgs.put("page", "1");

        this.requirements = new CommandRequirements.Builder(Permission.HELP)
                .build();
    }

    //----------------------------------------------//
    // Build the help pages
    //----------------------------------------------//

    @Override
    public void perform(CommandContext context) {
        FactionSettings settings = AtlasConfig.getInstance().getFaction();

        if (settings.isAutomaticHelp()) {

            List<FCommand> commands = new ArrayList<>();

            for (FCommand command : FactionsPlugin.getInstance().getBaseCommand().subCommands) {
                if (!command.isFeatureEnabled() || command.visibility == CommandVisibility.INVISIBLE
                        || !command.requirements.computeRequirements(context, false)) continue;

                commands.add(command);
            }

            int page = context.argAsInt(0, 1);
            int entries = settings.getHelpEntries();
            int maxPages = commands.size() / entries + (commands.size() % entries == 0 ? 0 : 1);

            if (page > maxPages) {
                TL.COMMAND_HELP_404.send(context.player, new Refactor("<page>", page));
                return;
            }

            MenuPage pages = MathUtility.getPageNumber(commands.size(), page, entries);

            TL.message(context.player, settings.getHelpHeader(),
                    new Refactor("<page>", page),
                    new Refactor("<max-pages>", maxPages));

            for (FCommand command : commands.subList(pages.getStart(), pages.getEnd())) {

                if (entries <= 0) break;

                TL.message(context.player, command.getUseageTemplate(true));

                entries--;
            }

            TL.message(context.player, settings.getHelpFooter());
            return;
        }

        String pageArg = context.argAsString(0, "1");
        List<String> page = settings.getHelpPages().get(pageArg);
        if (page == null || page.isEmpty()) {
            TL.COMMAND_HELP_404.send(context.player, new Refactor("<page>", pageArg));
            return;
        }
        for (String helpLine : page) {
            TL.message(context.player, FactionsPlugin.getInstance().getTextUtil().parse(helpLine));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_HELP_DESCRIPTION;
    }
}
