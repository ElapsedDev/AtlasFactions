package com.massivecraft.factions.commands;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.DashboardMenu;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;

public final class CmdDashboard extends FCommand {

    private final MenuType view;
    private final TL description;

    CmdDashboard(Permission permission, MenuType view, TL description, String... aliases) {
        this.view = view;
        this.description = description;
        addAlias(aliases);
        requirements = new CommandRequirements.Builder(permission).memberOnly().build();
        updateRole(AtlasConfig.getInstance().getActivity());
    }

    public void updateRole(ActivitySettings settings) {
        if (view == MenuType.ACTIVITY) requirements.role = settings.getActivityMinimum();
        if (view == MenuType.CONTRIBUTIONS) requirements.role = settings.getContributionsMinimum();
    }

    public boolean available() {
        ActivitySettings settings = AtlasConfig.getInstance().getActivity();
        if (view == MenuType.DASHBOARD) return settings.isMenuEnabled();
        return settings.isEnabled() && (view == MenuType.ACTIVITY
                ? settings.isActivityEnabled() : settings.isContributionsEnabled());
    }

    @Override
    public void perform(CommandContext context) {
        if (!available()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }
        new DashboardMenu(context, this, view).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return description;
    }
}
