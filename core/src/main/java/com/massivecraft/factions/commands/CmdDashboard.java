package com.massivecraft.factions.commands;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.DashboardMenu;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;

public final class CmdDashboard extends FCommand {

    private final MenuType view;
    private final TL description;

    CmdDashboard(Permission permission, MenuType view, TL description, String... aliases) {
        this.view = view;
        this.description = description;
        addAlias(aliases);
        if (view == MenuType.CHECK_HISTORY) optionalArgs.put("player", null);
        requirements = new CommandRequirements.Builder(permission).memberOnly().build();
        updateRole(AtlasConfig.getInstance().getActivity());
    }

    public void updateRole(ActivitySettings settings) {
        if (view == MenuType.ACTIVITY) requirements.role = settings.getActivityMinimum();
        if (view == MenuType.CONTRIBUTIONS) requirements.role = settings.getContributionsMinimum();
        if (view == MenuType.LEVELS || view == MenuType.QUESTS) {
            ProgressionSettings progression = AtlasConfig.getInstance().getFaction().getProgression();
            requirements.role = view == MenuType.LEVELS ? progression.getLevelRole() : progression.getQuestRole();
            visibility = available() ? CommandVisibility.VISIBLE : CommandVisibility.INVISIBLE;
        }
        CheckSettings checks = AtlasConfig.getInstance().getChecks();
        if (view == MenuType.CHECK) requirements.role = Role.fromString(checks.getRole());
        if (view == MenuType.CHECK_HISTORY) requirements.role = Role.fromString(checks.getHistoryRole());
        if (view == MenuType.CHECK_RANKINGS) requirements.role = Role.fromString(checks.getRankingsRole());
    }

    private boolean coordinationView() {
        return view == MenuType.ALERTS || view == MenuType.ALERT_SETTINGS || view == MenuType.DEFENSE;
    }

    public boolean available() {
        if (view == MenuType.LEVELS) return AtlasConfig.getInstance().getFaction().getProgression().isLevelsEnabled();
        if (view == MenuType.QUESTS) return AtlasConfig.getInstance().getFaction().getProgression().isQuestsEnabled();
        if (coordinationView()) {
            return AtlasConfig.getInstance().getCoordination().available(requirements.permission);
        }
        ActivitySettings settings = AtlasConfig.getInstance().getActivity();
        if (view == MenuType.DASHBOARD) return settings.isMenuEnabled();
        CheckSettings checks = AtlasConfig.getInstance().getChecks();
        if (view == MenuType.CHECK) return checks.isEnabled();
        if (view == MenuType.CHECK_HISTORY) return checks.isHistoryEnabled();
        if (view == MenuType.CHECK_RANKINGS) {
            return checks.isHistoryEnabled() && checks.isRankingsEnabled() && settings.isEnabled()
                    && (settings.tracks(ActivityMetric.WALL_CHECKS) || settings.tracks(ActivityMetric.BUFFER_CHECKS));
        }
        return settings.isEnabled() && (view == MenuType.ACTIVITY
                ? settings.isActivityEnabled() : settings.isContributionsEnabled());
    }

    public boolean available(CommandContext context) {
        if (!available()) return false;
        if (view == MenuType.LEVELS || view == MenuType.QUESTS) {
            if (!(context.faction instanceof MemoryFaction) || !context.faction.isNormal()) return false;
            if (context.fPlayer.isAlt() && !AtlasConfig.getInstance().getFaction().getProgression().isIncludeAlts()) {
                return false;
            }
        }
        if (view == MenuType.DASHBOARD || view == MenuType.ACTIVITY || view == MenuType.CONTRIBUTIONS) return true;
        if (coordinationView() && context.fPlayer.isAlt()
                && !AtlasConfig.getInstance().getCoordination().isIncludeAlts()) return false;
        if (view == MenuType.ALERT_SETTINGS) return CommandRestrictions.allows(context, "alerts settings");
        if (view == MenuType.CHECK_RANKINGS) return CommandRestrictions.allows(context, "checks top");
        return CommandRestrictions.allows(context, getAliases().get(0));
    }

    @Override
    public void perform(CommandContext context) {
        if (!available(context)) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }
        DashboardMenu.open(context, this, view);
    }

    @Override
    public TL getUsageTranslation() {
        return description;
    }
}
