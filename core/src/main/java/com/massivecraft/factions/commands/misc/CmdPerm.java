package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.PermissionMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.message.TL;

public class CmdPerm extends FCommand {

	public CmdPerm() {
		super();
		addAlias("perm");
		addAlias("perms");
		addAlias("permission");
		addAlias("permissions");

		this.requirements = new CommandRequirements.Builder(Permission.PERMISSIONS)
				.playerOnly()
				.memberOnly()
				.withAction(PermissableAction.PERMISSION)
				.build();

	}

	@Override
	public void perform(CommandContext context) {
		new PermissionMenu(context.player).displayMenu();
	}


	@Override
	public TL getUsageTranslation() {
		return TL.COMMAND_PERM_DESCRIPTION;
	}

}