package com.massivecraft.factions.commands.wand;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;

import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class CmdWandGive extends FCommand {

    public CmdWandGive() {
        addAlias("give");

        this.optionalArgs.put("<player>", "you");

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS).build();
    }

    @Override
    public void perform(CommandContext context) {

        Player player = context.argAsPlayer(0, context.player);

        boolean hasWand = false;

        for (ItemStack itemStack : player.getInventory().getContents()) {

            if (itemStack != null && itemStack.getType() == XMaterial.GOLDEN_AXE.parseMaterial()
                    && Compatibility.get().hasItemData(itemStack, "REGION_WAND")) {
                hasWand = true;
                break;
            }
        }

        if (!hasWand) {
            ItemStack itemStack = XMaterial.GOLDEN_AXE.parseItem();
            Compatibility.get().setItemString(itemStack, "REGION_WAND", context.faction.getTag());
            context.player.getInventory().addItem(itemStack);
        }

        TL.REGION_WAND_GIVEN.send(context.player);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.REGION_WAND_GIVE_DESCRIPTION;
    }
}
