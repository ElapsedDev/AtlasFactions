package com.massivecraft.factions.commands;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.menu.menus.DutyMenu;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.duties.Duties;
import com.massivecraft.factions.modules.duties.Duty;
import com.massivecraft.factions.modules.duties.Duty.Kind;
import com.massivecraft.factions.modules.duties.Duty.Priority;
import com.massivecraft.factions.modules.duties.DutyBoard;
import com.massivecraft.factions.modules.duties.DutyBoard.Action;
import com.massivecraft.factions.modules.duties.DutyBoard.Plan;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CmdDuties extends FCommand {

    public static final class Selection extends CommandContext {
        private final Duty duty;

        public Selection(Player player, Duty duty) {
            super(player, new ArrayList<>(), "f");
            this.duty = duty;
        }
    }

    private final boolean attendance;
    private final String route;

    public CmdDuties(boolean attendance) {
        this.attendance = attendance;
        route = attendance ? "attendance" : "tasks";
        addAlias(route);
        optionalArgs.put("action", null);
        requirements = new CommandRequirements.Builder(attendance ? Permission.ATTENDANCE : Permission.TASKS)
                .memberOnly().noErrorOnManyArgs().build();
    }

    @Override
    public TL getUsageTranslation() {
        return attendance ? TL.COMMAND_ATTENDANCE_DESCRIPTION : TL.COMMAND_TASKS_DESCRIPTION;
    }

    public boolean available(CommandContext context) {
        return isFeatureEnabled() && Duties.member(context.faction, context.fPlayer);
    }

    public boolean mayView(CommandContext context, String view) {
        if (!available(context)) return false;
        if (view.equals("team")) return attendance ? Duties.reports(context) : Duties.manage(context);
        if (view.equals("groups")) return attendance && Duties.reports(context)
                && AtlasConfig.getInstance().getDuties().isGroups();
        return view.isEmpty() || view.equals("mine") || view.equals("history");
    }

    @Override
    public void perform(CommandContext context) {
        if (!available(context) || !CommandRestrictions.allows(context, route)) {
            TL.DUTY_UNAVAILABLE.send(context.player);
            return;
        }
        String action = context.argAsString(0, "").toLowerCase(Locale.ROOT);
        int size = context.args.size();
        if (size <= 1 && mayView(context, action)) {
            new DutyMenu(context, this, attendance, action).open();
            return;
        }
        if (action.equals("help")) {
            TL.DUTY_HELP.send(context.player);
            TL.DUTY_ACTIONS.send(context.player);
            if (!attendance && Duties.manage(context)) TL.DUTY_MANAGE.send(context.player);
            return;
        }

        DutyBoard board = ((MemoryFaction) context.faction).getDuties();
        Action change = parse(Action.values(), action);
        if (change != null && size == 2 && attendance == (change == Action.CHECKIN)) {
            String number = context.argAsString(1);
            Duty row = number.matches("[1-9][0-9]{0,17}") ? board.find(Long.parseLong(number)) : null;
            boolean current = !(context instanceof Selection) || ((Selection) context).duty == row;
            boolean changed = current && Duties.act(context, row, change);
            (changed ? TL.DUTY_UPDATED : TL.DUTY_UNAVAILABLE).send(context.player);
            return;
        }
        if (attendance || !Duties.manage(context)) {
            TL.DUTY_UNAVAILABLE.send(context.player);
            return;
        }
        if (!manage(context, board, action)) TL.DUTY_INVALID.send(context.player);
    }

    private boolean manage(CommandContext context, DutyBoard board, String action) {
        DutySettings rules = AtlasConfig.getInstance().getDuties();
        Map<String, FPlayer> roster = new LinkedHashMap<>();
        for (FPlayer member : context.faction.getFPlayers()) {
            if (Duties.member(context.faction, member)) roster.put(member.getId(), member);
        }
        int size = context.args.size();
        if (action.equals("groups") && size == 1 && rules.isGroups()) {
            List<String> groups = board.groups();
            if (groups.isEmpty()) TL.DUTY_UNAVAILABLE.send(context.player);
            for (String name : groups) {
                List<String> names = new ArrayList<>();
                for (String id : board.group(name)) if (roster.containsKey(id)) names.add(roster.get(id).getName());
                TL.DUTY_GROUP.send(context.player, new Refactor("<group>", name),
                        new Refactor("<members>", String.join(", ", names)));
            }
            return true;
        }
        if (size < 3) return false;
        String target = context.argAsString(1).toLowerCase(Locale.ROOT);
        if (action.equals("group") && rules.isGroups()) {
            List<String> ids = new ArrayList<>();
            if (!(size == 3 && context.argAsString(2).equals("-"))) {
                for (int i = 2; i < size; i++) {
                    String id = resolve(roster, context.argAsString(i));
                    if (id == null) return false;
                    ids.add(id);
                }
            }
            synchronized (board) {
                if (!currentMembers(context, ids) || !board.setGroup(target, ids)) return false;
            }
            TL.DUTY_UPDATED.send(context.player);
            return true;
        }
        String group = target.startsWith("@") ? target.substring(1) : "";
        List<String> members;
        if (!group.isEmpty()) {
            members = board.group(group);
        } else if (target.equals("*") || target.equals("all")) {
            if (target.equals("all") && roster.values().stream()
                    .anyMatch(player -> "all".equalsIgnoreCase(player.getName()))) {
                TL.DUTY_AMBIGUOUS_TARGET.send(context.player);
                return true;
            }
            members = new ArrayList<>(roster.keySet());
        } else {
            String name = target.startsWith("player:") ? target.substring("player:".length()) : target;
            if (name.isEmpty()) return false;
            String id = resolve(roster, name);
            if (id == null) return false;
            members = Collections.singletonList(id);
        }
        Plan plan = plan(context, action, group, members);
        if (plan == null || !sourceEnabled(plan.getKind())) return false;
        int added;
        synchronized (board) {
            if (!currentMembers(context, members)) return false;
            added = board.assign(plan, rules, GameTime.millis());
        }
        if (added == 0) return false;
        Duties.publish(context.faction, GatewayEvent.TASK_ASSIGNED, added);
        TL.DUTY_ASSIGNED.send(context.player, new Refactor("<count>", added));
        return true;
    }

    // A leave removes the player from the roster before cleaning the board under the same lock.
    private static boolean currentMembers(CommandContext context, List<String> members) {
        Set<String> current = new HashSet<>();
        for (FPlayer member : context.faction.getFPlayers()) {
            if (Duties.member(context.faction, member)) current.add(member.getId());
        }
        return current.contains(context.fPlayer.getId()) && current.containsAll(members);
    }

    private static boolean sourceEnabled(Kind kind) {
        AtlasConfig config = AtlasConfig.getInstance();
        if (kind == Kind.WALLS) return config.getChecks().isEnabled() && config.getChecks().getWalls().isEnabled();
        if (kind == Kind.BUFFERS) return config.getChecks().isEnabled() && config.getChecks().getBuffers().isEnabled();
        if (kind == Kind.MISSIONS) return config.getFaction().isMissionsCommand();
        return kind != null;
    }

    private static Plan plan(CommandContext context, String action, String group, List<String> members) {
        List<String> args = context.args;
        if (args.size() < 5) return null;
        if (action.equals("assign")) {
            return new Plan(group, members, Kind.MANUAL, parse(Priority.values(), args.get(3)), tail(args, 4),
                    0, number(args.get(2)), 1, 0);
        }
        if (action.equals("event")) {
            return new Plan(group, members, Kind.EVENT, Priority.NORMAL, tail(args, 4),
                    number(args.get(2)), number(args.get(3)), 1, 0);
        }
        Kind kind = parse(Kind.values(), args.get(2));
        if (kind != Kind.WALLS && kind != Kind.BUFFERS && kind != Kind.MISSIONS) return null;
        if (action.equals("track") && args.size() >= 7) {
            return new Plan(group, members, kind, parse(Priority.values(), args.get(5)), tail(args, 6),
                    0, number(args.get(4)), number(args.get(3)), 0);
        }
        if (action.equals("rotate") && args.size() == 5 && number(args.get(4)) > 0) {
            return new Plan(group, members, kind, Priority.HIGH, kind.name(), 0,
                    number(args.get(3)), 1, number(args.get(4)));
        }
        return null;
    }

    private static String resolve(Map<String, FPlayer> roster, String name) {
        String match = null;
        for (FPlayer player : roster.values()) {
            if (!player.getName().equalsIgnoreCase(name)) continue;
            if (match != null) return null;
            match = player.getId();
        }
        return match;
    }

    private static int number(String text) {
        return text.matches("[0-9]{1,6}") ? Integer.parseInt(text) : -1;
    }

    private static String tail(List<String> args, int from) {
        return String.join(" ", args.subList(from, args.size())).trim();
    }

    private static <E extends Enum<E>> E parse(E[] values, String input) {
        for (E value : values) if (value.name().equalsIgnoreCase(input)) return value;
        return null;
    }
}
