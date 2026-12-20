package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CmdDashboard;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.commands.misc.CmdFtop;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.modules.competition.RaidReports.Participant;
import com.massivecraft.factions.modules.competition.RaidReports.Report;
import com.massivecraft.factions.modules.competition.TopHistory.Sample;
import com.massivecraft.factions.modules.competition.TopHistory.Summary;
import com.massivecraft.factions.persist.MemoryFaction;
import lombok.Value;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class CompetitionMenu extends Menu {

    private final MenuSettings layout = AtlasConfig.getInstance().getMenu();
    private final FactionTopSettings top = AtlasConfig.getInstance().getFactionTop();
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final CompetitionDisplay display = new CompetitionDisplay();
    private final Faction owner;
    private final FCommand command;
    private final String path;
    private final List<Faction> comparison = new ArrayList<>();
    private MemoryFaction selected;
    private Report report;
    private boolean timeline;
    private int category;
    private int page;
    private int last;

    public static void openRaids(CommandContext context, CmdDashboard command) {
        String action = context.args.isEmpty() ? "" : context.argAsString(0).toLowerCase(Locale.ROOT);
        if (!action.isEmpty() && !action.equals("history") && !action.equals("stats")) {
            TL.COMMAND_RAIDS_USAGE.send(context.player);
            return;
        }
        CompetitionMenu menu = new CompetitionMenu(context, command, MenuType.RAID_REPORTS,
                action.isEmpty() ? "raids" : "raids " + action);
        menu.open();
    }

    public static boolean openTop(CommandContext context, CmdFtop command, FactionTopSettings rules) {
        boolean defaultMenu = rules.isHistoryEnabled() && rules.isOpenMenu() && context.args.isEmpty();
        String action = defaultMenu ? "menu" : context.argAsString(0, "");
        action = action.toLowerCase(Locale.ROOT);
        if (!action.equals("menu") && !action.equals("history") && !action.equals("compare")) return false;
        if (!rules.isHistoryEnabled()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return true;
        }
        int count = context.args.size();
        CompetitionMenu menu = new CompetitionMenu(context, command, MenuType.TOP_HISTORY, "top " + action);
        if (action.equals("menu") && count <= 1) {
            menu.open();
        } else if (action.equals("history") && count <= 2) {
            Faction target = count == 1 ? context.faction : Factions.getInstance().getByTag(context.argAsString(1));
            if (target instanceof MemoryFaction && target.isNormal()) {
                menu.selected = (MemoryFaction) target;
                menu.open();
            } else TL.COMMAND_TOP_HISTORY_USAGE.send(context.player);
        } else if (action.equals("compare") && (count == 2 || count == 3)) {
            Faction left = count == 2 ? context.faction : Factions.getInstance().getByTag(context.argAsString(1));
            Faction right = Factions.getInstance().getByTag(context.argAsString(count - 1));
            if (left != null && right != null && left.isNormal() && right.isNormal() && left != right) {
                menu.comparison.addAll(Arrays.asList(left, right));
                menu.open();
            } else TL.COMMAND_TOP_HISTORY_USAGE.send(context.player);
        } else TL.COMMAND_TOP_HISTORY_USAGE.send(context.player);
        return true;
    }

    private CompetitionMenu(CommandContext context, FCommand command, MenuType type, String path) {
        super(context.player, type == MenuType.RAID_REPORTS ? AtlasConfig.getInstance().getMenu().getRaidsTitle()
                : AtlasConfig.getInstance().getMenu().getTopTitle(),
                Math.min(6, Math.max(2, AtlasConfig.getInstance().getMenu().getStatsRows())), type);
        this.owner = context.faction;
        this.command = command;
        this.path = path;
    }

    private void open() {
        if (!allowed()) {
            TL.GENERIC_COMMANDDISABLED.send(getPlayer());
            return;
        }
        draw();
        menuUpdate(() -> {
            if (!allowed()) {
                if (getPlayer() != null) getPlayer().closeInventory();
            } else if (getType() == MenuType.RAID_REPORTS) {
                draw();
            } else {
                payout();
            }
        });
        displayMenu();
    }

    private boolean allowed() {
        Player viewer = getPlayer();
        if (viewer == null || layout != AtlasConfig.getInstance().getMenu()
                || FactionsPlugin.getInstance().isLocked() || !command.isFeatureEnabled()) return false;
        CommandContext context = new CommandContext(viewer, new ArrayList<>(), "f");
        if (context.faction != owner || !command.requirements.computeRequirements(context, false)) return false;
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(viewer, context.fPlayer);
        if (!restrictions.allows("f", path)) return false;
        if (!comparison.isEmpty() && !restrictions.allows("f", "top compare "
                + comparison.get(0).getTag() + " " + comparison.get(1).getTag())) return false;
        if (command instanceof CmdDashboard) return ((CmdDashboard) command).available(context);
        if (!top.isEnabled() || !top.isHistoryEnabled()) return false;
        for (Faction faction : comparison) if (!current(faction)) return false;
        if (selected != null) return current(selected) && restrictions.allows("f", "top history " + selected.getTag());
        return !comparison.isEmpty() || restrictions.allows("f", "top menu");
    }

    private boolean current(Faction faction) {
        return Factions.getInstance().getFactionById(faction.getId()) == faction;
    }

    private void draw() {
        getInventory().clear();
        clearExecutors();
        if (getType() == MenuType.RAID_REPORTS) raids();
        else standings();
        footer();
        payout();
        fillEmpty(items.create(ItemIcons.DASHBOARD_FILL));
    }

    private int capacity() {
        return getInventory().getSize() - 9;
    }

    private <T> List<T> page(List<T> rows) {
        last = Math.max(0, (rows.size() - 1) / capacity());
        page = Math.min(last, page);
        if (rows.isEmpty()) setItem(capacity() / 2, items.create(ItemIcons.COMPETITION_EMPTY));
        return rows.subList(page * capacity(), Math.min(rows.size(), (page + 1) * capacity()));
    }

    private void raids() {
        MemoryFaction faction = (MemoryFaction) owner;
        int limit = AtlasConfig.getInstance().getRaid().getReportLimit();
        if (path.equals("raids stats")) {
            setItem(capacity() / 2, display.statistics(faction, faction.getRaidReports().recent(limit)));
            return;
        }
        List<Report> rows;
        if (path.equals("raids history")) {
            rows = faction.getRaidReports().recent(limit);
        } else {
            RaidReports.Snapshot snapshot = faction.raidSnapshot(limit);
            rows = new ArrayList<>(snapshot.getActive());
            rows.addAll(snapshot.getHistory());
        }
        if (report != null) {
            for (Report row : rows) {
                if (row.getStarted() == report.getStarted() && row.getAttackerId().equals(report.getAttackerId())
                        && row.getDefenderId().equals(report.getDefenderId())) {
                    if (timeline) {
                        int slot = 0;
                        for (ItemStack event : page(display.timeline(row))) setItem(slot++, event);
                    } else {
                        participants(row);
                    }
                    return;
                }
            }
            report = null;
        }
        int slot = 0;
        for (Report row : page(rows)) {
            setItem(slot++, display.report(row), event -> change(() -> {
                report = row;
                timeline = false;
            }));
        }
    }

    private void participants(Report row) {
        List<FPlayer> members = DashboardMenu.visibleMembers(new CommandContext(getPlayer(), new ArrayList<>(), "f"));
        members.removeIf(member -> {
            Participant entry = row.getParticipants().get(UUID.fromString(member.getId()));
            return entry == null || entry.isAttacker() != row.attacking(owner);
        });
        members.sort(Comparator.comparing(FPlayer::getName, String.CASE_INSENSITIVE_ORDER));
        int slot = 0;
        for (FPlayer member : page(members)) {
            Participant entry = row.getParticipants().get(UUID.fromString(member.getId()));
            setItem(slot++, display.participant(member.getName(), entry));
        }
    }

    @Value
    private static class Standing {
        MemoryFaction faction;
        Summary summary;
        long metric;
    }

    private void standings() {
        int slot = 0;
        if (selected != null) {
            for (Sample sample : page(selected.getTopHistory().recent(top.getHistoryLimit()))) {
                setItem(slot++, display.sample(selected.getTag(), sample));
            }
            return;
        }
        String key = top.getCategories().get(category);
        List<Standing> rows = new ArrayList<>();
        List<Faction> factions = comparison.isEmpty() ? Factions.getInstance().getAllFactions() : comparison;
        for (Faction faction : factions) {
            if (!(faction instanceof MemoryFaction) || !faction.isNormal()) continue;
            MemoryFaction team = (MemoryFaction) faction;
            Summary summary = team.getTopHistory().summary(top.getMaxGapSeconds());
            Long metric = summary == null ? null : summary.metric(key);
            if (metric == null && comparison.isEmpty()) continue;
            rows.add(new Standing(team, summary, metric == null ? Long.MIN_VALUE : metric));
        }
        rows.sort(Comparator.comparingLong(Standing::getMetric).reversed().thenComparing(row -> row.faction.getId()));
        for (Standing row : page(rows)) {
            int position = page * capacity() + slot + 1;
            if (row.metric == Long.MIN_VALUE) {
                setItem(slot++, items.create(ItemIcons.TOP_UNRANKED, new Refactor("<faction>", row.faction.getTag()),
                        new Refactor("<category>", display.label("top-" + key))));
            } else {
                setItem(slot++, display.standing(row.faction, row.summary, key, position),
                        event -> change(() -> selected = row.faction));
            }
        }
    }

    private void payout() {
        if (getType() == MenuType.TOP_HISTORY && top.getPayoutAt() > 0) {
            for (MenuEntry.Item button : layout.getStatsButtons()) {
                if (!button.getId().equals("payout") || button.getSlot() < 0 || button.getSlot() > 8) continue;
                int slot = capacity() + button.getSlot();
                if (!hasExecutor(slot)) setItem(slot, display.payout(button, top.getPayoutAt()));
            }
        }
    }

    private void footer() {
        boolean raids = getType() == MenuType.RAID_REPORTS;
        boolean detail = selected != null || report != null;
        CommandContext context = new CommandContext(getPlayer(), new ArrayList<>(), "f");
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(context.player, context.fPlayer);
        for (MenuEntry.Item button : layout.getStatsButtons()) {
            int slot = capacity() + button.getSlot();
            if (button.getSlot() < 0 || button.getSlot() > 8 || hasExecutor(slot)) continue;
            ClickRunnable click;
            switch (button.getId()) {
                case "previous":
                    if (page == 0) continue;
                    click = event -> changePage(page - 1);
                    break;
                case "next":
                    if (page == last) continue;
                    click = event -> changePage(page + 1);
                    break;
                case "sort":
                    if (raids || detail || top.getCategories().size() == 1) continue;
                    click = event -> change(() -> category = (category + 1) % top.getCategories().size());
                    break;
                case "raid-timeline":
                    if (!raids || !detail) continue;
                    setItem(slot, items.create(button, new Refactor("<view>", display.label(
                            timeline ? "raid-members" : "raid-timeline"))), event -> change(() -> timeline = !timeline));
                    continue;
                case "raid-history":
                case "raid-summary":
                    if (!raids || detail) continue;
                    String destination = button.getId().equals("raid-history") ? "raids history" : "raids stats";
                    if (path.equals(destination)) destination = "raids";
                    String target = destination;
                    if (!DashboardMenu.canOpen(target, context, restrictions)) continue;
                    setItem(slot, items.create(button, new Refactor("<view>", display.label(
                            target.equals("raids") ? "raid-all" : button.getId()))), event -> navigate(target));
                    continue;
                case "back":
                    if (!detail || path.equals("top history")) {
                        String backTarget = detail ? "top menu" : "menu";
                        if (!DashboardMenu.canOpen(backTarget, context, restrictions)) continue;
                        click = event -> navigate(backTarget);
                    } else {
                        click = event -> change(() -> {
                            report = null;
                            selected = null;
                        });
                    }
                    break;
                default: continue;
            }
            String back = detail ? (raids ? "raid-return" : "top-return") : "menu-back";
            setItem(slot, items.create(button, new Refactor("<back>", display.label(back)),
                    new Refactor("<page>", page + 1), new Refactor("<pages>", last + 1),
                    new Refactor("<sort>", display.label("top-" + top.getCategories().get(category)))), click);
        }
    }

    private void navigate(String target) {
        Player player = getPlayer();
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        plugin.getTaskScheduler().runForEntityDelayed("competition-" + getPlayerUUID(), player, 1L, () -> {
            if (Menu.getMenu(player) != this || !allowed()) return;
            CommandContext context = new CommandContext(player, new ArrayList<>(), "f");
            if (!DashboardMenu.canOpen(target, context, CommandRestrictions.forPlayer(player, context.fPlayer))) return;
            context.args.addAll(Arrays.asList(target.split(" ")));
            plugin.getBaseCommand().execute(context);
        });
    }

    private void change(Runnable select) {
        if (!allowed()) return;
        MemoryFaction previous = selected;
        select.run();
        if (!allowed()) {
            selected = previous;
            return;
        }
        page = 0;
        draw();
    }

    private void changePage(int next) {
        if (!allowed()) return;
        page = next;
        draw();
    }
}
