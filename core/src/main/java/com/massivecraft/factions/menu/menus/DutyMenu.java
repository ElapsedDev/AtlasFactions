package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CmdDuties;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.duties.Duties;
import com.massivecraft.factions.modules.duties.Duty;
import com.massivecraft.factions.modules.duties.Duty.Kind;
import com.massivecraft.factions.modules.duties.Duty.State;
import com.massivecraft.factions.modules.duties.DutyReport;
import com.massivecraft.factions.modules.duties.DutyReport.Totals;
import com.massivecraft.factions.persist.MemoryFaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class DutyMenu extends Menu {

    private final DutySettings rules = AtlasConfig.getInstance().getDuties();
    private final MenuSettings layout = AtlasConfig.getInstance().getMenu();
    private final DateTimeFormatter date = DateTimeFormatter.ofPattern("MMM d HH:mm z", Locale.ENGLISH)
            .withZone(AtlasConfig.getInstance().getActivity().getZone());
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final FPlayer viewer;
    private final MemoryFaction owner;
    private final CmdDuties command;
    private final String route;
    private final String view;
    private final boolean attendance;
    private int page;
    private boolean pending;

    public DutyMenu(CommandContext context, CmdDuties command, boolean attendance, String view) {
        super(context.player, AtlasConfig.getInstance().getMenu().getDutyTitle()
                        .replace("<board>", label(attendance ? "attendance" : "tasks"))
                        .replace("<view>", label(view.isEmpty() ? "mine" : view)),
                Math.min(6, Math.max(3, AtlasConfig.getInstance().getMenu().getDutyRows())),
                attendance ? MenuType.ATTENDANCE : MenuType.TASKS);
        viewer = context.fPlayer;
        owner = (MemoryFaction) context.faction;
        this.command = command;
        this.attendance = attendance;
        this.view = view;
        route = attendance ? "attendance" : "tasks";
    }

    private static String label(String key) {
        return AtlasConfig.getInstance().getMenu().getDutyLabels().getOrDefault(key.toLowerCase(Locale.ROOT), key);
    }

    public void open() {
        if (!allowed()) return;
        draw();
        menuUpdate(() -> {
            if (allowed()) draw();
            else if (getPlayer() != null) getPlayer().closeInventory();
        });
        displayMenu();
    }

    private boolean allowed() {
        if (getPlayer() == null || rules != AtlasConfig.getInstance().getDuties()
                || layout != AtlasConfig.getInstance().getMenu() || FactionsPlugin.getInstance().isLocked()) return false;
        CommandContext current = new CommandContext(getPlayer(), new ArrayList<>(), "f");
        return current.fPlayer == viewer && current.faction == owner && command.mayView(current, view)
                && command.requirements.computeRequirements(current, false)
                && CommandRestrictions.forPlayer(current.player, viewer).allows("f", (route + " " + view).trim());
    }

    private void draw() {
        getInventory().clear();
        clearExecutors();
        long now = GameTime.millis();
        List<Duty> rows = owner.getDuties().entries();
        Map<String, FPlayer> roster = new LinkedHashMap<>();
        for (FPlayer member : owner.getFPlayers()) {
            if (Duties.member(owner, member)) roster.put(member.getId(), member);
        }
        CommandContext current = new CommandContext(getPlayer(), new ArrayList<>(), "f");
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(getPlayer(), viewer);
        int slot = 0;
        if (attendance && !view.equals("history")) {
            DutyReport report = new DutyReport(rows, now, date.getZone(), rules.eventsEnabled());
            if (view.equals("team") || view.equals("groups")) {
                standings(report, roster, now);
                slot = -1;
            } else {
                summary(slot++, viewer.getName(), "", report, report.getMembers().getOrDefault(viewer.getId(), new Totals()));
            }
        }
        if (slot >= 0) {
            boolean history = view.equals("history");
            boolean team = view.equals("team");
            rows.removeIf(row -> row.closed(now) != history || (!team && !row.getMember().equals(viewer.getId()))
                    || (row.getKind() == Kind.EVENT ? !rules.eventsEnabled() : attendance));
            if (history) rows.sort(Comparator.comparingLong((Duty row) ->
                    row.getCompleted() == 0 ? row.getDue() : row.getCompleted()).reversed());
            else rows.sort(Comparator.comparing(Duty::getPriority).thenComparingLong(Duty::getDue));
            boolean checkin = DashboardMenu.canOpen("attendance", current, restrictions);
            for (Duty row : page(rows, slot)) {
                entry(slot++, row, roster.get(row.getMember()), now, checkin, restrictions);
            }
        }

        String other = attendance ? "tasks" : "attendance";
        if (!view.isEmpty()) route("mine", route, restrictions);
        for (String target : new String[]{"history", "team", "groups"}) {
            if (!view.equals(target) && command.mayView(current, target)) route(target, route + " " + target, restrictions);
        }
        if (DashboardMenu.canOpen(other, current, restrictions)) route("switch", other, restrictions);
        if (DashboardMenu.canOpen("menu", current, restrictions)) route("back", "menu", restrictions);
        route("help", route + " help", restrictions);
        fillEmpty(items.create(ItemIcons.DASHBOARD_FILL));
    }

    private void standings(DutyReport report, Map<String, FPlayer> roster, long now) {
        boolean groups = view.equals("groups");
        Map<String, Totals> totals = groups ? report.getGroups() : report.getMembers();
        List<String> ids = new ArrayList<>(groups ? totals.keySet() : roster.keySet());
        Totals empty = new Totals();
        ids.sort(Comparator.comparingInt((String id) -> totals.getOrDefault(id, empty).contributions()).reversed()
                .thenComparing(id -> groups ? id : roster.get(id).getName(), String.CASE_INSENSITIVE_ORDER));
        int slot = 0;
        for (String id : page(ids, 0)) {
            FPlayer member = groups ? null : roster.get(id);
            String status = Duties.inactive(member, rules, now) ? label("inactive") : "";
            summary(slot++, groups ? id : member.getName(), status, report, totals.getOrDefault(id, empty));
        }
    }

    private void summary(int slot, String name, String status, DutyReport report, Totals total) {
        setItem(slot, items.create(ItemIcons.DUTY_SUMMARY, new Refactor("<name>", name), new Refactor("<status>", status),
                new Refactor("<week>", format(report.getWeekStart())), new Refactor("<done>", total.getDone()),
                new Refactor("<missed>", total.getMissed()), new Refactor("<rate>", total.rate()),
                new Refactor("<attended>", total.getAttended()), new Refactor("<absent>", total.getAbsent()),
                new Refactor("<contributions>", total.contributions()), new Refactor("<open>", total.getOpen()),
                new Refactor("<scheduled>", total.getScheduled()), new Refactor("<review>", total.getReview())));
    }

    private String format(long time) {
        return date.format(Instant.ofEpochMilli(time));
    }

    private void entry(int slot, Duty row, FPlayer member, long now, boolean checkin, CommandRestrictions restrictions) {
        State state = row.state(now);
        boolean own = row.getMember().equals(viewer.getId());
        String action = "";
        if (own && state == State.OPEN && row.getKind() == Kind.EVENT && checkin) action = "checkin";
        if (own && state == State.OPEN && row.getKind() == Kind.MANUAL) action = "submit";
        if (!own && state == State.REVIEW && view.equals("team")) action = "approve";
        String target = (action.equals("checkin") ? "attendance " : "tasks ") + action + " " + row.getId();
        if (!action.isEmpty() && !restrictions.allows("f", target)) action = "";
        ItemStack card = items.create(ItemIcons.DUTY_ENTRY, new Refactor("<id>", row.getId()),
                new Refactor("<title>", row.getTitle()), new Refactor("<member>", member == null ? label("none") : member.getName()),
                new Refactor("<group>", row.getGroup().isEmpty() ? label("none") : row.getGroup()),
                new Refactor("<kind>", label(row.getKind().name())), new Refactor("<priority>", label(row.getPriority().name())),
                new Refactor("<state>", label(state.name())), new Refactor("<progress>", row.getProgress()),
                new Refactor("<goal>", row.getGoal()), new Refactor("<start>", format(row.getStart())),
                new Refactor("<due>", format(row.getDue())), new Refactor("<action>", action.isEmpty() ? "" : label(action)));
        if (action.isEmpty()) setItem(slot, card);
        else click(slot, card, () -> run(target, row));
    }

    private <T> List<T> page(List<T> rows, int offset) {
        int capacity = getInventory().getSize() - 9 - offset;
        int last = Math.max(0, (rows.size() - 1) / capacity);
        page = Math.min(page, last);
        if (page > 0) button("previous", () -> page--);
        if (page < last) button("next", () -> page++);
        if (rows.isEmpty()) setItem(capacity / 2, items.create(ItemIcons.DUTY_EMPTY));
        return rows.subList(page * capacity, Math.min(rows.size(), (page + 1) * capacity));
    }

    private void route(String id, String path, CommandRestrictions restrictions) {
        if (restrictions.allows("f", path)) button(id, () -> run(path, null));
    }

    private void button(String id, Runnable action) {
        for (MenuEntry.Item button : layout.getDutyButtons()) {
            if (!button.getId().equals(id) || button.getSlot() < 0 || button.getSlot() > 8) continue;
            int slot = getInventory().getSize() - 9 + button.getSlot();
            if (!hasExecutor(slot)) click(slot, items.create(button,
                    new Refactor("<board>", label(attendance ? "tasks" : "attendance"))), action);
        }
    }

    private void click(int slot, ItemStack item, Runnable action) {
        setItem(slot, item, event -> {
            Player player = getPlayer();
            if (pending || player == null) return;
            pending = true;
            FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed("duties-menu-" + getPlayerUUID(), player, 1L, () -> {
                pending = false;
                if (Menu.getMenu(player) != this) return;
                if (!allowed()) {
                    player.closeInventory();
                    return;
                }
                action.run();
                if (Menu.getMenu(player) == this && allowed()) draw();
            });
        });
    }

    private void run(String path, Duty selected) {
        CmdDuties.Selection current = new CmdDuties.Selection(getPlayer(), selected);
        if (current.fPlayer != viewer || current.faction != owner
                || !CommandRestrictions.forPlayer(current.player, viewer).allows("f", path)) return;
        if (path.endsWith(" help")) current.player.closeInventory();
        Collections.addAll(current.args, path.split(" "));
        FactionsPlugin.getInstance().getBaseCommand().execute(current);
    }
}
