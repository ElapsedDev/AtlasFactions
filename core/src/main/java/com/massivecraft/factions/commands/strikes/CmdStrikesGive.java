package com.massivecraft.factions.commands.strikes;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.FactionStrikeInfo;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class CmdStrikesGive extends FCommand {


    public CmdStrikesGive() {
        super();
        addAlias("give");
        this.requiredArgs.add(0, "faction");
        this.requiredArgs.add(1, "text");

        this.requirements = new CommandRequirements.Builder(Permission.STRIKES_ADD)
                .noErrorOnManyArgs()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        Faction target = context.argAsFaction(0);

        if (target == null || target.isSystemFaction()) {
            TL.COMMAND_STRIKES_TARGET_INVALID.send(context.player, new Refactor("<faction>", context.argAsString(0)));
            return;
        }

        String text = TextUtil.implode(context.args, " ").replaceAll("%", "");
        FactionStrikeInfo strikeInfo = new FactionStrikeInfo(context.player, target, text);

        target.addStrike(strikeInfo);

        TL.COMMAND_STRIKES_SELF_GIVE.send(context.player, new Refactor("<faction>", target.getTag()));

        for (Player player : Bukkit.getOnlinePlayers()) {
            TL.COMMAND_STRIKES_ALL_GIVE.send(player, new Refactor("<faction>", target.getTag()), new Refactor("<reason>", text));
        }
    }


    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_STRIKES_GIVE_DESCRIPTION;
    }

}
