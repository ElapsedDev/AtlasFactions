package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CmdRecruitment;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.modules.recruitment.Recruitment;
import com.massivecraft.factions.modules.recruitment.RecruitmentDirectory.Decision;
import com.massivecraft.factions.modules.recruitment.RecruitmentPrompt;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.persist.MemoryFaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static com.massivecraft.factions.menu.menus.RecruitmentDisplay.label;

public final class RecruitmentMenu extends Menu {

    private enum View { PLAYERS, TEAMS, PLAYER_EDIT, TEAM_EDIT, PROFILE, PERSONAL, INBOX, HISTORY }

    private final RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
    private final MenuSettings layout = AtlasConfig.getInstance().getMenu();
    private final RecruitmentDisplay display = new RecruitmentDisplay();
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final View view;
    private final MemoryFPlayer viewer;
    private final Faction owner;
    private final FCommand command;
    private final String path;
    private String filter = "";
    private String value = "";
    private String field;
    private MemoryFPlayer candidate;
    private MemoryFaction team;
    private Application selected;
    private int page;
    private int last;
    private boolean clickPending;

    private RecruitmentMenu(CommandContext context, CmdRecruitment command, View view) {
        super(context.player, AtlasConfig.getInstance().getMenu().getRecruitmentTitle()
                        .replace("<view>", label(view.name().toLowerCase(Locale.ROOT).replace('_', '-'))),
                Math.min(6, Math.max(3, AtlasConfig.getInstance().getMenu().getRecruitmentRows())), MenuType.RECRUITMENT);
        this.view = view;
        viewer = (MemoryFPlayer) context.fPlayer;
        owner = context.faction;
        this.command = command;
        path = (command.getAliases().get(0) + " " + String.join(" ", context.args)).trim();
    }

    public static void profile(CommandContext context, CmdRecruitment command, MemoryFPlayer target) {
        RecruitmentMenu menu = new RecruitmentMenu(context, command, View.PROFILE);
        menu.candidate = target;
        menu.open();
    }

    public static void applications(CommandContext context, CmdRecruitment command, String action) {
        View view = action.equals("mine") ? View.PERSONAL : action.equals("history") ? View.HISTORY : View.INBOX;
        new RecruitmentMenu(context, command, view).open();
    }

    public static void edit(CommandContext context, CmdRecruitment command, boolean team) {
        new RecruitmentMenu(context, command, team ? View.TEAM_EDIT : View.PLAYER_EDIT).open();
    }

    public static void browse(CommandContext context, CmdRecruitment command, boolean teams) {
        RecruitmentMenu menu = new RecruitmentMenu(context, command, teams ? View.TEAMS : View.PLAYERS);
        if (context.args.size() > 1) {
            menu.filter = context.argAsString(1).toLowerCase(Locale.ROOT);
            menu.value = String.join(" ", context.args.subList(2, context.args.size()));
            if (Listing.options(menu.rules, menu.filter).stream().noneMatch(menu.value::equalsIgnoreCase)) {
                TL.RECRUIT_INVALID.send(context.player);
                return;
            }
        }
        menu.open();
    }

    private void open() {
        if (!allowed()) {
            TL.RECRUIT_UNAVAILABLE.send(getPlayer());
            return;
        }
        draw();
        menuUpdate(() -> {
            if (!allowed()) {
                if (getPlayer() != null) getPlayer().closeInventory();
            } else draw();
        });
        displayMenu();
    }

    private CommandContext context() {
        return new CommandContext(getPlayer(), new ArrayList<>(), "f");
    }

    private boolean allowed() {
        if (getPlayer() == null || layout != AtlasConfig.getInstance().getMenu()
                || rules != AtlasConfig.getInstance().getRecruitment() || FactionsPlugin.getInstance().isLocked()
                || !command.isFeatureEnabled()) return false;
        CommandContext current = context();
        if (current.fPlayer != viewer || current.faction != owner || !command.requirements.computeRequirements(current, false)
                || !CommandRestrictions.forPlayer(current.player, viewer).allows("f", path)) return false;
        if ((view == View.INBOX || view == View.HISTORY || view == View.TEAM_EDIT) && !Recruitment.manager(current)) return false;
        long now = GameTime.millis();
        if (team != null && (Factions.getInstance().getFactionById(team.getId()) != team
                || !team.getRecruitment().visible(now))) return false;
        if (selected != null) {
            if (candidate == null || candidate.getCandidate().history().stream().noneMatch(entry -> entry == selected)) return false;
            return view == View.PERSONAL ? candidate == viewer
                    : selected.pending(now) && selected.getTeam().equals(Application.key(owner)) && !candidate.hasFaction();
        }
        return candidate == null || candidate == viewer
                || (!candidate.hasFaction() && candidate.getCandidate().profile().visible(now));
    }

    private void draw() {
        getInventory().clear();
        clearExecutors();
        last = 0;
        if (field != null) choices();
        else if (selected != null) details();
        else if (candidate != null) profile();
        else if (team != null) faction();
        else if (view == View.PLAYER_EDIT || view == View.TEAM_EDIT) editor();
        else if (view == View.INBOX || view == View.PERSONAL || view == View.HISTORY) applications();
        else browse();
        if (page > 0) button("previous", () -> page--);
        if (page < last) button("next", () -> page++);
        if (field != null || selected != null || (candidate != null && view != View.PROFILE) || team != null) {
            button("back", () -> {
                field = null;
                selected = null;
                candidate = null;
                team = null;
                page = 0;
            });
        } else if (view == View.PLAYER_EDIT || view == View.PROFILE) route("back", "lff");
        else if (view == View.TEAM_EDIT) route("back", "recruit");
        else if (view == View.HISTORY) route("back", "applications");
        else if (viewer.hasFaction()) route("back", "menu");
        else route("back", view == View.PERSONAL ? "lff" : "applications mine");
        fillEmpty(items.create(ItemIcons.DASHBOARD_FILL));
    }

    private void browse() {
        boolean players = view == View.PLAYERS;
        long now = GameTime.millis();
        int slot = 0;
        if (players) {
            List<MemoryFPlayer> rows = new ArrayList<>(Recruitment.directory().listed(now));
            rows.removeIf(row -> !row.getCandidate().profile().matches(filter, value));
            rows.sort(Comparator.comparing(MemoryFPlayer::getRecruitmentName, String.CASE_INSENSITIVE_ORDER));
            for (MemoryFPlayer row : page(rows)) {
                Listing listing = row.getCandidate().profile().copy();
                if (!listing.visible(now)) continue;
                int index = slot++;
                action(index, display.card(row.getRecruitmentName(), listing, null), () -> candidate = row);
            }
        } else {
            List<MemoryFaction> rows = new ArrayList<>();
            for (Faction row : Factions.getInstance().getAllFactions()) {
                if (!(row instanceof MemoryFaction) || !row.isNormal()) continue;
                Listing listing = ((MemoryFaction) row).getRecruitment();
                if (listing.visible(now) && listing.matches(filter, value)) rows.add((MemoryFaction) row);
            }
            rows.sort(Comparator.comparing(Faction::getTag, String.CASE_INSENSITIVE_ORDER));
            for (MemoryFaction row : page(rows)) {
                Listing listing = row.getRecruitment().copy();
                if (!listing.visible(now)) continue;
                action(slot++, card(row, listing), () -> team = row);
            }
        }
        if (slot == 0) setItem(capacity() / 2, items.create(ItemIcons.RECRUIT_EMPTY));
        if (players || Recruitment.manager(context())) route("edit", players ? "lff edit" : "recruit edit");
        route(players ? "teams" : "players", players ? "recruit" : "lff");
        route("applications", Recruitment.manager(context()) ? "applications" : "applications mine");
        button("filter", () -> { field = "filter"; page = 0; });
    }

    private ItemStack card(MemoryFaction faction, Listing listing) {
        return display.card(faction.getTag(), listing, faction, canRun("top history " + faction.getTag()));
    }

    private void faction() {
        Listing entry = team.getRecruitment().copy();
        if (!entry.visible(GameTime.millis())) return;
        setItem(4, card(team, entry));
        if (Recruitment.eligible(viewer, team)) route("apply", "apply " + team.getTag());
    }

    private void profile() {
        Listing entry = candidate.getCandidate().profile().copy();
        if (candidate != viewer && !entry.visible(GameTime.millis())) return;
        setItem(4, display.card(candidate.getRecruitmentName(), entry, null));
        if (viewer == candidate) route("edit", "lff edit");
        else if (Recruitment.manager(context()) && Recruitment.eligible(candidate, owner)) {
            route("invite", "lff invite " + candidate.getRecruitmentName());
        }
    }

    private void editor() {
        boolean player = view == View.PLAYER_EDIT;
        Listing listing = player ? viewer.getCandidate().profile().copy() : ((MemoryFaction) owner).getRecruitment().copy();
        setItem(4, player ? display.card(viewer.getRecruitmentName(), listing, null) : card((MemoryFaction) owner, listing));
        String route = player ? "lff " : "recruit ";
        option(10, "role", String.join(", ", listing.getRoles()));
        option(11, "region", listing.getRegion());
        option(12, "schedule", listing.getSchedule());
        option(13, "experience", listing.getExperience());
        option(14, "zone", listing.getZone());
        action(15, display.field(label("about"), listing.getAbout(), true), () -> hint(route + "edit about "));
        if (player && rules.isStatistics()) {
            action(16, display.field(label("stats"), Boolean.toString(listing.isStatistics()), true),
                    () -> run(route + "edit stats " + (listing.isStatistics() ? "off" : "on")));
        }
        if (listing.visible(GameTime.millis())) route("remove", player ? "lff remove" : "recruit close");
        else if (!player || !viewer.hasFaction()) route("publish", player ? "lff publish" : "recruit open");
    }

    private void option(int slot, String name, String current) {
        action(slot, display.field(label(name), current, true), () -> { field = name; page = 0; });
    }

    private void choices() {
        boolean editing = view == View.PLAYER_EDIT || view == View.TEAM_EDIT;
        boolean filterMenu = field.equals("filter");
        List<String> options = new ArrayList<>(filterMenu
                ? Arrays.asList("role", "region", "schedule", "experience", "zone") : Listing.options(rules, field));
        options.add("-");
        int slot = 0;
        for (String choice : page(options)) {
            String text = choice.equals("-") ? label("clear") : filterMenu ? label(choice) : choice;
            action(slot++, display.field(label(field), text, true), () -> {
                if (editing) run((view == View.PLAYER_EDIT ? "lff" : "recruit") + " edit " + field + " " + choice);
                else if (filterMenu && !choice.equals("-")) {
                    field = choice;
                    return;
                } else {
                    filter = choice.equals("-") ? "" : field;
                    value = choice;
                }
                field = null;
                page = 0;
            });
        }
    }

    private void applications() {
        long now = GameTime.millis();
        int slot = 0;
        if (view == View.PERSONAL) {
            for (Application entry : page(viewer.getCandidate().history())) {
                application(slot++, viewer, entry);
            }
        } else if (view == View.HISTORY) {
            // Once an application closes only its status card is available to recruiters.
            for (Decision decision : page(Recruitment.directory().history(owner, now, rules.getHistoryLimit()))) {
                setItem(slot++, display.application(decision.name, decision.entry));
            }
        } else {
            route("history", "applications history");
            List<MemoryFPlayer> rows = Recruitment.directory().inbox(owner, now);
            rows.sort(Comparator.comparing(MemoryFPlayer::getRecruitmentName, String.CASE_INSENSITIVE_ORDER));
            for (MemoryFPlayer player : page(rows)) {
                Application entry = player.getCandidate().pending(Application.key(owner), now);
                if (entry != null) application(slot++, player, entry);
            }
        }
        if (slot == 0) setItem(capacity() / 2, items.create(ItemIcons.RECRUIT_EMPTY));
        route("teams", "recruit");
    }

    private void application(int slot, MemoryFPlayer player, Application entry) {
        action(slot, display.application(player.getRecruitmentName(), entry), () -> {
            candidate = player;
            selected = entry;
        });
    }

    private void details() {
        String name = candidate.getRecruitmentName();
        setItem(4, display.application(name, selected));
        for (int i = 0; i < selected.getQuestions().size(); i++) {
            setItem(10 + i, display.field(selected.getQuestions().get(i), selected.getAnswers().get(i), false));
        }
        if (view == View.PERSONAL) {
            Faction destination = Factions.getInstance().getFactionById(selected.factionId());
            if (destination != null && selected.getTeam().equals(Application.key(destination))
                    && selected.pending(GameTime.millis())) route("withdraw", "applications withdraw " + destination.getTag());
            return;
        }
        if (rules.isNotes()) {
            setItem(15, display.field(label("note"), selected.getNote(), false));
            if (canRun("applications note " + name)) {
                button("note", () -> {
                    RecruitmentPrompt prompt = RecruitmentPrompt.note(owner, candidate, selected);
                    viewer.setRecruitmentPrompt(prompt);
                    hint("applications note " + prompt.getArgument() + " ");
                });
            }
        }
        if (rules.playersEnabled() && canRun("profile " + name)) {
            Listing profile = candidate.getCandidate().profile().copy();
            if (profile.visible(GameTime.millis())) setItem(16, display.card(name, profile, null));
        }
        route("accept", "applications accept " + name);
        route("shortlist", "applications shortlist " + name);
        route("decline", "applications decline " + name);
    }

    private int capacity() {
        return getInventory().getSize() - 9;
    }

    private <T> List<T> page(List<T> entries) {
        last = Math.max(0, (entries.size() - 1) / capacity());
        page = Math.min(page, last);
        return entries.subList(page * capacity(), Math.min(entries.size(), (page + 1) * capacity()));
    }

    private void button(String id, Runnable click) {
        for (MenuEntry.Item button : layout.getRecruitmentButtons()) {
            if (!button.getId().equals(id) || button.getSlot() < 0 || button.getSlot() > 8) continue;
            int slot = capacity() + button.getSlot();
            if (!hasExecutor(slot)) action(slot, items.create(button), click);
        }
    }

    private void action(int slot, ItemStack item, Runnable click) {
        setItem(slot, item, event -> {
            Player player = getPlayer();
            if (player == null || clickPending) return;
            clickPending = true;
            FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed("recruit-" + getPlayerUUID(), player, 1L, () -> {
                clickPending = false;
                if (Menu.getMenu(player) != this) return;
                if (!allowed()) {
                    player.closeInventory();
                    return;
                }
                click.run();
                if (Menu.getMenu(player) != this) return;
                if (allowed()) draw();
                else player.closeInventory();
            });
        });
    }

    private void hint(String input) {
        Player player = getPlayer();
        player.closeInventory();
        new AtlasMessage(TL.RECRUIT_HINT.toString(new Refactor("<command>", input)))
                .suggest("/f " + input).send(player);
    }

    private void route(String id, String target) {
        if (canRun(target)) button(id, () -> run(target));
    }

    private boolean canRun(String target) {
        CommandContext current = context();
        CommandRestrictions restrictions = CommandRestrictions.forPlayer(current.player, viewer);
        String root = target.equals("applications mine") || target.startsWith("applications withdraw ")
                ? "applications mine" : target.split(" ", 2)[0];
        return restrictions.allows("f", target) && DashboardMenu.canOpen(root, current, restrictions);
    }

    private void run(String target) {
        if (!canRun(target)) return;
        // The selected player, application or faction must still own the name used by the command.
        if (candidate != null && candidate != viewer) {
            String name = candidate.getRecruitmentName();
            if (!Recruitment.directory().tracked(candidate)) return;
            if ((target.startsWith("lff invite ") || target.startsWith("applications ")) && !target.endsWith(" " + name)) return;
        }
        CommandContext current = new CmdRecruitment.MenuContext(getPlayer(), candidate, selected, team);
        if (current.fPlayer != viewer || current.faction != owner) return;
        // An imported faction tag can contain spaces. Pass it as a single argument in both directions.
        if (target.startsWith("apply ")) {
            String tag = target.substring("apply ".length());
            if (team == null || Factions.getInstance().getByTag(tag) != team) return;
            if (!rules.getQuestions().isEmpty()) current.player.closeInventory();
            Collections.addAll(current.args, "apply", tag);
        } else if (target.startsWith("applications withdraw ")) {
            String tag = target.substring("applications withdraw ".length());
            Faction destination = Factions.getInstance().getByTag(tag);
            if (destination == null || selected == null || !selected.getTeam().equals(Application.key(destination))) return;
            Collections.addAll(current.args, "applications", "withdraw", tag);
        } else {
            Collections.addAll(current.args, target.split(" "));
        }
        FactionsPlugin.getInstance().getBaseCommand().execute(current);
    }
}
