package com.massivecraft.factions.commands;

import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.CompetitionMenu;
import com.massivecraft.factions.menu.menus.DashboardMenu;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.Times;

public final class CmdDashboard extends FCommand {

    private final MenuType view;
    private final TL description;

    CmdDashboard(Permission permission, MenuType view, TL description, String... aliases) {
        this.view = view;
        this.description = description;
        addAlias(aliases);
        if (view == MenuType.RAID_REPORTS) optionalArgs.put("history|stats", null);
        if (view == MenuType.CHECK_HISTORY) optionalArgs.put("player", null);
        if (view == MenuType.ACHIEVEMENTS) optionalArgs.put("progress|completed", null);
        if (view == MenuType.PERKS) {
            optionalArgs.put("active|activate|reset", null);
            optionalArgs.put("id", null);
        }
        requirements = new CommandRequirements.Builder(permission).memberOnly().build();
        updateRole(AtlasConfig.getInstance().getActivity());
    }

    public void updateRole(ActivitySettings settings) {
        if (view == MenuType.RAID_REPORTS) requirements.role = Role.fromString(AtlasConfig.getInstance().getRaid().getReportRole());
        if (view == MenuType.ACTIVITY) requirements.role = settings.getActivityMinimum();
        if (view == MenuType.CONTRIBUTIONS) requirements.role = settings.getContributionsMinimum();
        if (progressionView()) {
            ProgressionSettings progression = AtlasConfig.getInstance().getFaction().getProgression();
            if (view == MenuType.LEVELS) requirements.role = progression.getLevelRole();
            if (view == MenuType.QUESTS) requirements.role = progression.getQuestRole();
            if (view == MenuType.ACHIEVEMENTS) requirements.role = progression.getRewards().getAchievementRole();
            if (view == MenuType.PERKS) requirements.role = progression.getRewards().getPerkRole();
            visibility = available() ? CommandVisibility.VISIBLE : CommandVisibility.INVISIBLE;
        }
        CheckSettings checks = AtlasConfig.getInstance().getChecks();
        if (view == MenuType.CHECK) requirements.role = Role.fromString(checks.getRole());
        if (view == MenuType.CHECK_HISTORY) requirements.role = Role.fromString(checks.getHistoryRole());
        if (view == MenuType.CHECK_RANKINGS) requirements.role = Role.fromString(checks.getRankingsRole());
    }

    private boolean progressionView() {
        return view == MenuType.LEVELS || view == MenuType.QUESTS || view == MenuType.ACHIEVEMENTS || view == MenuType.PERKS;
    }

    private boolean coordinationView() {
        return view == MenuType.ALERTS || view == MenuType.ALERT_SETTINGS || view == MenuType.DEFENSE;
    }

    public boolean available() {
        if (view == MenuType.RAID_REPORTS) return AtlasConfig.getInstance().getRaid().isReportsEnabled();
        if (view == MenuType.LEVELS) return AtlasConfig.getInstance().getFaction().getProgression().isLevelsEnabled();
        if (view == MenuType.QUESTS) return AtlasConfig.getInstance().getFaction().getProgression().isQuestsEnabled();
        if (view == MenuType.ACHIEVEMENTS) return AtlasConfig.getInstance().getFaction().getProgression()
                .getRewards().isAchievementsEnabled();
        if (view == MenuType.PERKS) return AtlasConfig.getInstance().getFaction().getProgression()
                .getRewards().isPerksEnabled();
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
        if (view == MenuType.RAID_REPORTS && (!(context.faction instanceof MemoryFaction)
                || !context.faction.isNormal() || (context.fPlayer.isAlt()
                && !AtlasConfig.getInstance().getRaid().isReportAlts()))) return false;
        if (progressionView()) {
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
        if (view == MenuType.RAID_REPORTS) {
            CompetitionMenu.openRaids(context, this);
            return;
        }
        if (!context.args.isEmpty()) {
            String action = context.argAsString(0);
            if (view == MenuType.ACHIEVEMENTS && !action.equalsIgnoreCase("progress")
                    && !action.equalsIgnoreCase("completed")) {
                TL.COMMAND_ACHIEVEMENTS_USAGE.send(context.player);
                return;
            }
            if (view == MenuType.PERKS && !(context.args.size() == 1 && action.equalsIgnoreCase("active"))) {
                if (context.args.size() == 2 && action.equalsIgnoreCase("activate")) {
                    change(context, context.argAsString(1));
                } else if (context.args.size() == 1 && action.equalsIgnoreCase("reset")) {
                    change(context, null);
                } else {
                    TL.COMMAND_PERKS_USAGE.send(context.player);
                }
                return;
            }
        }
        DashboardMenu.open(context, this, view);
    }

    public static boolean canManagePerks(CommandContext context) {
        return !FactionsPlugin.getInstance().isLocked() && !context.fPlayer.isAlt() && !context.fPlayer.isAdminBypassing()
                && context.fPlayer.getRole().isAtLeast(AtlasConfig.getInstance().getFaction()
                .getProgression().getRewards().getManageRole()) && Permission.PERKS_MANAGE.has(context.player);
    }

    private void change(CommandContext context, String id) {
        ProgressionSettings rules = AtlasConfig.getInstance().getFaction().getProgression();
        FactionProgress progress = ((MemoryFaction) context.faction).getProgress();
        PerkSelection.Result result;
        long now;
        // Raid start and end commit both sides under the registry lock. Do not release it between
        // reading the flags and updating the faction's selection.
        synchronized (Factions.getInstance()) {
            synchronized (context.faction) {
                now = GameTime.millis();
                if (context.fPlayer.getFaction() != context.faction || !canManagePerks(context)
                        || rules != AtlasConfig.getInstance().getFaction().getProgression()) {
                    result = PerkSelection.Result.DENIED;
                } else {
                    result = progress.changePerk(rules, id, now, context.faction.isCurrentlyRaiding()
                            || context.faction.isRaidTimerActive());
                }
            }
        }
        if (rules.isGateway() && (result == PerkSelection.Result.ACTIVATED || result == PerkSelection.Result.RESET)) {
            GatewayBridge.publish(context.faction, id == null ? GatewayEvent.PERKS_RESET : GatewayEvent.PERK_ACTIVATED,
                    context.fPlayer.getName(), id == null ? "" : id);
        }
        TL message = TL.valueOf("COMMAND_PERKS_" + result.name());
        if (result == PerkSelection.Result.COOLDOWN) {
            long remaining = progress.view(rules, null, now).getPerks().getNextChange() - now;
            message.send(context.player, new Refactor("<remaining>", Times.getDurationBreakdown(remaining)));
        } else if (result == PerkSelection.Result.ACTIVATED) {
            message.send(context.player, new Refactor("<name>", rules.getRewards().getPerks().get(id).getName()));
        } else {
            message.send(context.player);
        }
    }

    @Override
    public TL getUsageTranslation() {
        return description;
    }
}
