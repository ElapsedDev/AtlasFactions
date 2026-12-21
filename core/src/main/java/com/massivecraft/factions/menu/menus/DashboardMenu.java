package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CmdConfirmCheck;
import com.massivecraft.factions.commands.CmdCoordination;
import com.massivecraft.factions.commands.CmdDashboard;
import com.massivecraft.factions.commands.CmdDuties;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.commands.FCmdRoot;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.modules.recruitment.Recruitment;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.util.HeadBuilder;
import com.massivecraft.factions.util.Times;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public final class DashboardMenu extends Menu {

    private final Faction faction;
    private final CmdDashboard command;
    private final String historyMemberId;
    private final String filter;
    private final MenuSettings layout = AtlasConfig.getInstance().getMenu();
    private final ActivitySettings settings = AtlasConfig.getInstance().getActivity();
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final List<String> sorts = new ArrayList<>();
    private ActivityPeriod period = settings.getPeriod();
    private int sort;
    private int page;

    public static void open(CommandContext context, CmdDashboard command, MenuType view) {
        String memberId = null;
        if (view == MenuType.CHECK_HISTORY && !context.args.isEmpty()) {
            String name = context.argAsString(0);
            for (FPlayer member : visibleMembers(context)) {
                if (member.getName().equalsIgnoreCase(name)) {
                    memberId = member.getId();
                    break;
                }
            }
            if (memberId == null) {
                TL.COMMAND_CHECKS_UNKNOWN.send(context.player);
                return;
            }
        }
        new DashboardMenu(context, command, view, memberId).displayMenu();
    }

    public DashboardMenu(CommandContext context, CmdDashboard command, MenuType view) {
        this(context, command, view, null);
    }

    private DashboardMenu(CommandContext context, CmdDashboard command, MenuType view, String memberId) {
        super(context.player, title(view), rows(view), view);
        this.command = command;
        this.faction = context.faction;
        this.historyMemberId = memberId;
        this.filter = context.args.isEmpty() ? "" : context.argAsString(0);
        if (view == MenuType.CHECK_RANKINGS) sorts.add("checks-total");
        for (ActivityMetric metric : ActivityMetric.values()) {
            if (shows(metric) && settings.tracks(metric)) sorts.add(metric.key());
        }
        sorts.add("name");
        refresh();
        menuUpdate(this::refresh);
    }

    private static String title(MenuType view) {
        MenuSettings menu = AtlasConfig.getInstance().getMenu();
        if (view == MenuType.DASHBOARD) return menu.getDashboardTitle();
        if (view == MenuType.LEVELS) return menu.getLevelsTitle();
        if (view == MenuType.ACHIEVEMENTS) return menu.getAchievementsTitle();
        if (view == MenuType.PERKS) return menu.getPerksTitle();
        if (view == MenuType.QUESTS) return menu.getQuestsTitle();
        if (view == MenuType.DEFENSE) return menu.getDefenseTitle();
        if (view == MenuType.ALERTS) return menu.getAlertsTitle();
        if (view == MenuType.ALERT_SETTINGS) return menu.getAlertSettingsTitle();
        if (view == MenuType.CHECK) return menu.getChecksTitle();
        if (view == MenuType.CHECK_HISTORY) return menu.getCheckHistoryTitle();
        if (view == MenuType.CHECK_RANKINGS) return menu.getCheckRankingsTitle();
        return view == MenuType.ACTIVITY ? menu.getActivityTitle() : menu.getContributionsTitle();
    }

    private static int rows(MenuType view) {
        MenuSettings menu = AtlasConfig.getInstance().getMenu();
        if (view == MenuType.CHECK) return Math.min(6, Math.max(1, menu.getChecksRows()));
        if (view == MenuType.DEFENSE) return Math.min(6, Math.max(1, menu.getDefenseRows()));
        if (view == MenuType.ALERT_SETTINGS) return Math.min(6, Math.max(1, menu.getAlertSettingsRows()));
        int rows = view == MenuType.DASHBOARD ? Math.max(1, menu.getDashboardRows()) : Math.max(2, menu.getStatsRows());
        return Math.min(6, rows);
    }

    private boolean shows(ActivityMetric metric) {
        if (getType() == MenuType.CHECK_RANKINGS) {
            return metric == ActivityMetric.WALL_CHECKS || metric == ActivityMetric.BUFFER_CHECKS;
        }
        return metric.isContribution() == (getType() == MenuType.CONTRIBUTIONS);
    }

    private boolean authorized(CommandContext context) {
        return context.faction == faction && layout == AtlasConfig.getInstance().getMenu()
                && !FactionsPlugin.getInstance().isLocked() && command.available(context)
                && command.requirements.computeRequirements(context, false);
    }

    private void refresh() {
        refresh(false);
    }

    private void refresh(boolean fromClick) {
        Player viewer = getPlayer();
        if (viewer == null) return;
        CommandContext context = new CommandContext(viewer, new ArrayList<>(), "f");
        if (!authorized(context)) {
            if (Menu.getMenu(viewer) != this) return;
            if (fromClick) {
                afterClick(viewer, this::refresh);
            } else {
                viewer.closeInventory();
            }
            return;
        }
        clearExecutors();
        getInventory().clear();
        if (getType() == MenuType.DASHBOARD) {
            shortcuts(context);
        } else if (getType() == MenuType.LEVELS || getType() == MenuType.QUESTS
                || getType() == MenuType.ACHIEVEMENTS || getType() == MenuType.PERKS) {
            ProgressionDisplay display = new ProgressionDisplay((MemoryFaction) faction, context.fPlayer.getId());
            if (getType() == MenuType.LEVELS) {
                history(context, display.levels(), display::level, ItemIcons.STATS_EMPTY);
            } else if (getType() == MenuType.ACHIEVEMENTS) {
                history(context, display.achievements(filter), display::achievement, ItemIcons.ACHIEVEMENTS_EMPTY);
            } else if (getType() == MenuType.PERKS) {
                boolean manage = CmdDashboard.canManagePerks(context);
                CommandRestrictions restrictions = CommandRestrictions.forPlayer(viewer, context.fPlayer);
                Predicate<PerkSelection.Choice> allowed = choice -> restrictions.allows(context.alias, activationCommand(choice));
                history(context, display.perks(filter), choice -> display.perk(choice, manage, allowed.test(choice)),
                        ItemIcons.PERKS_EMPTY, choice -> manage && choice.canActivate() && allowed.test(choice)
                                ? event -> navigate(activationCommand(choice)) : null);
            } else {
                history(context, display.quests(), display::quest, ItemIcons.STATS_EMPTY);
            }
        } else if (getType() == MenuType.ALERTS || getType() == MenuType.ALERT_SETTINGS) {
            alerts(context);
        } else if (getType() == MenuType.CHECK || getType() == MenuType.CHECK_HISTORY || getType() == MenuType.DEFENSE) {
            checks(context);
        } else {
            ranking(context);
        }
        fillEmpty(items.create(ItemIcons.DASHBOARD_FILL));
    }

    private void checks(CommandContext context) {
        if (!(faction instanceof MemoryFaction)) return;
        CheckDisplay display = new CheckDisplay((MemoryFaction) faction, visibleMembers(context));
        if (getType() == MenuType.CHECK_HISTORY) {
            history(context, display.history(historyMemberId), display::entry, ItemIcons.CHECK_HISTORY_EMPTY);
            return;
        }
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(context.player, context.fPlayer);
        CoordinationDisplay defense = getType() == MenuType.DEFENSE ? new CoordinationDisplay(context) : null;
        for (MenuEntry.Item button : defense == null ? layout.getChecksButtons() : layout.getDefenseButtons()) {
            int slot = button.getSlot();
            if (slot < 0 || slot >= getInventory().getSize() || hasExecutor(slot)) continue;
            String target = defense == null ? display.command(button.getId()) : defense.command(button.getId(), display);
            if (target == null || !canOpen(target, context, restrictions)) continue;
            ItemStack item = defense == null ? display.button(button) : defense.button(button, display);
            setItem(slot, item, event -> navigate(target));
        }
    }

    private void alerts(CommandContext context) {
        if (!(faction instanceof MemoryFaction)) return;
        CoordinationDisplay display = new CoordinationDisplay(context);
        if (getType() == MenuType.ALERTS) {
            history(context, display.history(), display::entry, ItemIcons.ALERT_HISTORY_EMPTY);
            return;
        }
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(context.player, context.fPlayer);
        for (MenuEntry.Item button : layout.getAlertSettingsButtons()) {
            int slot = button.getSlot();
            if (slot < 0 || slot >= getInventory().getSize() || hasExecutor(slot)) continue;
            if ("back".equals(button.getId()) && canOpen("defense", context, restrictions)) {
                setItem(slot, items.create(button), event -> navigate("defense"));
                continue;
            }
            SettingsMenu.FactionSettings setting = display.preference(button.getId());
            if (setting == null) continue;
            setItem(slot, display.preferenceButton(button, setting), event -> afterClick(context.player, () -> {
                CommandContext current = new CommandContext(context.player, new ArrayList<>(), "f");
                if (authorized(current) && canOpen("alerts settings", current,
                        CommandRestrictions.forPlayer(current.player, current.fPlayer))) {
                    current.fPlayer.toggleSetting(setting);
                }
                refresh();
            }));
        }
    }

    private <T> void history(CommandContext context, List<T> entries, Function<T, ItemStack> render, ItemIcons empty) {
        history(context, entries, render, empty, ignored -> null);
    }

    private <T> void history(CommandContext context, List<T> entries, Function<T, ItemStack> render,
                             ItemIcons empty, Function<T, ClickRunnable> action) {
        int size = getInventory().getSize() - 9;
        int last = Math.max(0, (entries.size() - 1) / size);
        page = Math.min(page, last);
        int start = page * size;
        for (int i = start; i < Math.min(start + size, entries.size()); i++) {
            T entry = entries.get(i);
            ClickRunnable click = action.apply(entry);
            if (click == null) setItem(i - start, render.apply(entry));
            else setItem(i - start, render.apply(entry), click);
        }
        if (entries.isEmpty()) setItem(size / 2, items.create(empty));
        footer(context, size, last);
    }

    private void shortcuts(CommandContext context) {
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(context.player, context.fPlayer);
        Refactor[] summary = {
                new Refactor("<faction>", faction.getTag()),
                new Refactor("<members>", faction.getSize()),
                new Refactor("<online>", faction.getFPlayersWhereOnline(true, context.fPlayer).size()),
                new Refactor("<points>", faction.getPoints())
        };
        for (MenuEntry.Item item : layout.getDashboardShortcuts()) {
            int slot = item.getSlot();
            if (slot < 0 || slot >= getInventory().getSize() || getInventory().getItem(slot) != null) continue;
            if (item.getId().equals("overview")) {
                setItem(slot, items.create(item, summary));
            } else {
                String target = "applications".equals(item.getId()) && !Recruitment.manager(context)
                        ? "applications mine" : item.getId();
                if (canOpen(target, context, restrictions)) {
                    setItem(slot, items.create(item, summary), event -> navigate(target));
                }
            }
        }
    }

    private static String activationCommand(PerkSelection.Choice choice) {
        return "perks activate " + choice.getPerk().getId();
    }

    private static FCommand destination(String id) {
        FCmdRoot root = FactionsPlugin.getInstance().getBaseCommand();
        FactionSettings config = AtlasConfig.getInstance().getFaction();
        if (id.startsWith("perks activate ")) return root.cmdPerks;
        switch (id) {
            case "achievements": return root.cmdAchievements;
            case "perks": return root.cmdPerks;
            case "tasks": return root.cmdTasks;
            case "attendance": return root.cmdAttendance;
            case "profile": return root.cmdProfile;
            case "lff": return root.cmdLff;
            case "recruit": return root.cmdRecruit;
            case "applications":
            case "applications mine": return root.cmdApplications;
            case "apply": return root.cmdApply;
            case "menu": return root.cmdMenu;
            case "levels": return root.cmdLevels;
            case "quests": return root.cmdQuests;
            case "activity": return root.cmdActivity;
            case "contributions": return root.cmdContributions;
            case "check": return root.cmdCheck;
            case "check walls": return root.cmdCheckWalls;
            case "check buffers": return root.cmdCheckBuffers;
            case "checks": return root.cmdChecks;
            case "checks top": return root.cmdChecksTop;
            case "defense": return root.cmdDefense;
            case "alerts": return root.cmdAlerts;
            case "alerts settings": return root.cmdAlertsSettings;
            case "rally": return root.cmdRally;
            case "rally set": return root.cmdRallySet;
            case "rally clear": return root.cmdRallyClear;
            case "ping": return root.cmdPing;
            case "raid": return root.cmdRaid;
            case "raids history":
            case "raids stats":
            case "raids": return root.cmdRaids;
            case "top menu":
            case "top": return AtlasConfig.getInstance().getFactionTop().isHistoryEnabled() ? root.cmdFtop : null;
            case "mission": return root.cmdMission;
            case "upgrades": return config.isUpgradesCommand() ? root.cmdUpgrades : null;
            case "shop": return config.isFactionShopCommand() ? root.cmdShop : null;
            case "vault": return config.isVaultCommand() ? root.cmdVault : null;
            case "warp": return config.isWarpCommand() ? root.cmdFWarp : null;
            case "shield": return config.isFactionShieldsCommand() ? root.cmdShield : null;
            case "logs": return config.isLogsCommand() ? root.cmdLogs : null;
            case "settings": return config.isPlayerSettingsCommand() ? root.cmdSettings : null;
            default: return null;
        }
    }

    static boolean canOpen(String id, CommandContext context, CommandRestrictions restrictions) {
        if ("top".equals(id) && !restrictions.allows(context.alias, "top menu")) return false;
        if ("applications".equals(id) && !Recruitment.manager(context)) return false;
        FCommand target = destination(id);
        return target != null && target.isFeatureEnabled()
                && (!(target instanceof CmdDuties) || ((CmdDuties) target).available(context))
                && (!(target instanceof CmdDashboard) || ((CmdDashboard) target).available(context))
                && (!(target instanceof CmdCoordination) || ((CmdCoordination) target).available(context))
                && (!(target instanceof CmdConfirmCheck) || ((CmdConfirmCheck) target).available())
                && restrictions.allows(context.alias, id)
                && target.requirements.computeRequirements(context, false);
    }

    private void afterClick(Player viewer, Runnable action) {
        // Bukkit inventory transitions must run after the click, and only for the original menu.
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        plugin.getTaskScheduler().runForEntityDelayed("dashboard-" + getPlayerUUID(), viewer, 1L, () -> {
            if (Menu.getMenu(viewer) == this) action.run();
        });
    }

    private void navigate(String id) {
        Player viewer = getPlayer();
        if (viewer == null) return;
        afterClick(viewer, () -> {
            CommandContext context = new CommandContext(viewer, new ArrayList<>(), "f");
            if (!authorized(context) || !canOpen(id, context, CommandRestrictions.forPlayer(viewer, context.fPlayer))) {
                refresh();
                return;
            }
            Collections.addAll(context.args, id.split(" "));
            if ("top".equals(id)) context.args.add("menu");
            FactionsPlugin.getInstance().getBaseCommand().execute(context);
            if (Menu.getMenu(viewer) == this) refresh();
        });
    }

    private static boolean canViewAlts(CommandContext context) {
        return AtlasConfig.getInstance().getActivity().isIncludeAlts() && AtlasConfig.getInstance().getFaction().isAltCommand()
                && FactionsPlugin.getInstance().getBaseCommand().cmdAlts.cmdAltList.requirements
                        .computeRequirements(context, false);
    }

    static List<FPlayer> visibleMembers(CommandContext context) {
        Faction faction = context.faction;
        Set<FPlayer> roster = faction.getFPlayers();
        boolean includeAlts = canViewAlts(context);
        if (includeAlts) roster.addAll(faction.getAltPlayers());
        List<FPlayer> members = new ArrayList<>();
        for (FPlayer member : roster) {
            if (member.isOnline() && !member.isOnlineAndVisibleTo(context.player)) continue;
            if (member.getFaction() != faction || (member.isAlt() && !includeAlts)) continue;
            members.add(member);
        }
        return members;
    }

    private void ranking(CommandContext context) {
        long now = GameTime.millis();
        List<FPlayer> members = visibleMembers(context);
        boolean includeAlts = canViewAlts(context);
        Map<FPlayer, Map<String, BigDecimal>> scores = new HashMap<>();
        for (FPlayer member : members) {
            Map<String, BigDecimal> values = MemberActivity.snapshot(faction, member.getId(), period, now);
            if (getType() == MenuType.CHECK_RANKINGS) {
                values = new HashMap<>(values);
                values.put("checks-total", values.getOrDefault("wall-checks", BigDecimal.ZERO)
                        .add(values.getOrDefault("buffer-checks", BigDecimal.ZERO)));
            }
            scores.put(member, values);
        }
        String key = sorts.get(sort);
        Comparator<FPlayer> byName = Comparator.comparing(FPlayer::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(FPlayer::getId);
        members.sort(Comparator.comparing((FPlayer member) -> scores.get(member).getOrDefault(key, BigDecimal.ZERO))
                .reversed().thenComparing(byName));

        int size = getInventory().getSize() - 9;
        int last = Math.max(0, (members.size() - 1) / size);
        page = Math.min(page, last);
        int start = page * size;
        for (int i = start; i < Math.min(start + size, members.size()); i++) {
            FPlayer member = members.get(i);
            if (member.getFaction() != faction || (member.isAlt() && !includeAlts)) continue;
            setItem(i - start, entry(member, scores.get(member), now));
        }
        if (members.isEmpty()) setItem(size / 2, items.create(ItemIcons.STATS_EMPTY));
        footer(context, size, last);
    }

    private ItemStack entry(FPlayer member, Map<String, BigDecimal> scores, long now) {
        String name = member.getName();
        List<Refactor> values = new ArrayList<>();
        values.add(new Refactor("<player>", name));
        values.add(new Refactor("<role>", member.getRole().translation.toString()));
        values.add(new Refactor("<period>", periodLabel()));
        if (getType() == MenuType.ACTIVITY) {
            String seen = Times.getDurationBreakdown(now - member.getLastLoginTime());
            values.add(new Refactor("<status>", member.isOnline() ? label("online")
                    : label("offline").replace("<elapsed>", seen)));
        }
        for (ActivityMetric metric : ActivityMetric.values()) {
            if (!shows(metric)) continue;
            BigDecimal value = scores.getOrDefault(metric.key(), BigDecimal.ZERO);
            String text = metric == ActivityMetric.PLAYTIME ? Times.getDurationBreakdown(value.longValue())
                    : value.stripTrailingZeros().toPlainString();
            values.add(new Refactor("<" + metric.key() + ">", settings.tracks(metric) ? text : label("disabled")));
        }
        ItemIcons icon = getType() == MenuType.ACTIVITY ? ItemIcons.ACTIVITY_ENTRY : ItemIcons.CONTRIBUTIONS_ENTRY;
        if (getType() == MenuType.CHECK_RANKINGS) {
            icon = ItemIcons.CHECK_RANKING_ENTRY;
            values.add(new Refactor("<checks-total>", scores.get("checks-total").stripTrailingZeros().toPlainString()));
        }
        ItemStack base = layout.isStatsPlayerHeads() ? HeadBuilder.getInstance().getCustomPlayerSkull(name) : null;
        return items.create(icon, base, values.toArray(new Refactor[0]));
    }

    private void footer(CommandContext context, int start, int last) {
        boolean history = getType() == MenuType.CHECK_HISTORY || getType() == MenuType.ALERTS
                || getType() == MenuType.LEVELS || getType() == MenuType.QUESTS
                || getType() == MenuType.ACHIEVEMENTS || getType() == MenuType.PERKS;
        String back = backDestination();
        for (MenuEntry.Item button : layout.getStatsButtons()) {
            int slot = start + button.getSlot();
            if (button.getSlot() < 0 || button.getSlot() > 8 || hasExecutor(slot)) continue;
            String id = button.getId();
            ClickRunnable click;
            switch (id) {
                case "previous":
                    if (page == 0) continue;
                    click = event -> changePage(page - 1);
                    break;
                case "next":
                    if (page == last) continue;
                    click = event -> changePage(page + 1);
                    break;
                case "back":
                    if (!canOpen(back, context, CommandRestrictions.forPlayer(context.player, context.fPlayer))) continue;
                    click = event -> navigate(back);
                    break;
                case "period":
                    if (history) continue;
                    click = event -> {
                        ActivityPeriod[] periods = ActivityPeriod.values();
                        period = periods[(period.ordinal() + 1) % periods.length];
                        changePage(0);
                    };
                    break;
                case "sort":
                    if (history) continue;
                    click = event -> {
                        sort = (sort + 1) % sorts.size();
                        changePage(0);
                    };
                    break;
                default:
                    continue;
            }
            setItem(slot, items.create(button, new Refactor("<period>", periodLabel()),
                    new Refactor("<sort>", label(sorts.get(sort))), new Refactor("<page>", page + 1),
                    new Refactor("<pages>", last + 1), new Refactor("<back>", label(back + "-back"))), click);
        }
    }

    private String backDestination() {
        if (getType() == MenuType.ALERTS) return "defense";
        if (getType() == MenuType.CHECK_HISTORY || getType() == MenuType.CHECK_RANKINGS) return "check";
        return "menu";
    }

    private void changePage(int next) {
        page = next;
        refresh(true);
    }

    private String periodLabel() {
        return label(period.name().toLowerCase(Locale.ROOT));
    }

    private String label(String key) {
        return layout.getStatsLabels().getOrDefault(key, key);
    }
}
