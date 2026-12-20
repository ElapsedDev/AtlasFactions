package com.massivecraft.factions.commands;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.menu.menus.RecruitmentMenu;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Application.Status;
import com.massivecraft.factions.modules.recruitment.Candidate;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.modules.recruitment.Recruitment;
import com.massivecraft.factions.modules.recruitment.RecruitmentPrompt;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CmdRecruitment extends FCommand {

    // Preserve the card identity through normal root dispatch, including all command restrictions.
    public static final class MenuContext extends CommandContext {
        private final MemoryFPlayer candidate;
        private final Application selected;
        private final MemoryFaction team;

        public MenuContext(Player player, MemoryFPlayer candidate, Application selected, MemoryFaction team) {
            super(player, new ArrayList<>(), "f");
            this.candidate = candidate;
            this.selected = selected;
            this.team = team;
        }
    }

    private final TL description;
    private final String route;

    public CmdRecruitment(Permission permission, TL description, String route) {
        this.description = description;
        this.route = route;
        addAlias(route);
        CommandRequirements.Builder builder = new CommandRequirements.Builder(permission).playerOnly();
        if (permission == Permission.PROFILE) optionalArgs.put("player", null);
        else if (permission == Permission.RECRUIT_ADMIN) {
            requiredArgs.add("remove|block|unblock");
            requiredArgs.add("player|faction");
            requiredArgs.add("name");
        } else {
            if (permission == Permission.APPLY) requiredArgs.add("faction");
            optionalArgs.put(permission == Permission.APPLY ? "answers" : "action", null);
            builder.noErrorOnManyArgs();
        }
        requirements = builder.build();
    }

    @Override
    public TL getUsageTranslation() {
        return description;
    }

    @Override
    public void perform(CommandContext context) {
        if (!CommandRestrictions.allows(context, route) || !(context.fPlayer instanceof MemoryFPlayer)) {
            TL.RECRUIT_UNAVAILABLE.send(context.player);
            return;
        }
        MemoryFPlayer player = (MemoryFPlayer) context.fPlayer;
        player.setName(context.player.getName());
        String action = context.argAsString(0, "").toLowerCase(Locale.ROOT);
        switch (requirements.permission) {
            case PROFILE:
                MemoryFPlayer target = action.isEmpty() || action.equalsIgnoreCase(player.getRecruitmentName())
                        ? player : Recruitment.directory().findListed(context.argAsString(0), GameTime.millis());
                if (target == null) TL.RECRUIT_UNAVAILABLE.send(context.player);
                else RecruitmentMenu.profile(context, this, target);
                break;
            case APPLY: apply(context, player); break;
            case APPLICATIONS: applications(context, action, player); break;
            case RECRUIT_ADMIN: moderate(context, action); break;
            default: listing(context, action, player);
        }
    }

    private void listing(CommandContext context, String action, MemoryFPlayer player) {
        boolean team = requirements.permission == Permission.RECRUIT;
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        int count = context.args.size();
        if (action.isEmpty() || action.equals("browse")) {
            RecruitmentMenu.browse(context, this, team);
            return;
        }
        if (team && !Recruitment.manager(context)) {
            TL.RECRUIT_UNAVAILABLE.send(context.player);
            return;
        }
        if (!team && action.equals("invite") && count == 2) {
            MemoryFPlayer target = context instanceof MenuContext ? ((MenuContext) context).candidate
                    : Recruitment.directory().findListed(context.argAsString(1), GameTime.millis());
            if (target != null && Recruitment.invite(context, target)) return;
            TL.RECRUIT_UNAVAILABLE.send(context.player);
            return;
        }
        Listing listing = team ? ((MemoryFaction) context.faction).getRecruitment() : player.getCandidate().profile();
        if (action.equals("edit")) {
            if (count == 1) {
                RecruitmentMenu.edit(context, this, team);
                return;
            }
            String field = context.argAsString(1).toLowerCase(Locale.ROOT);
            boolean live;
            boolean edited;
            synchronized (listing) {
                live = listing.visible(GameTime.millis());
                edited = !(team && field.equals("stats")) && listing.edit(rules, field, tail(context, 2));
            }
            if (!edited) {
                TL.RECRUIT_INVALID.send(context.player);
                return;
            }
            if (live && team) Recruitment.publish(context.faction, GatewayEvent.RECRUITMENT_CLOSED, "");
            if (!team) Recruitment.directory().track(player);
            TL.RECRUIT_EDITED.send(context.player);
        } else if (count == 1 && action.equals(team ? "open" : "publish")) {
            boolean published;
            if (team) published = listing.publish(rules, GameTime.millis(), 0, 0);
            else {
                synchronized (player.getCandidate()) {
                    boolean stats = rules.isStatistics() && listing.copy().isStatistics();
                    published = !player.hasFaction() && !player.isAlt() && listing.publish(rules, GameTime.millis(),
                            stats ? player.getKills() : 0, stats ? player.getDeaths() : 0);
                    if (published) Recruitment.directory().track(player);
                }
            }
            if (!published) TL.RECRUIT_CANNOT_PUBLISH.send(context.player);
            else {
                if (team) Recruitment.publish(context.faction, GatewayEvent.RECRUITMENT_OPENED, "");
                TL.RECRUIT_PUBLISHED.send(context.player, new Refactor("<hours>", rules.getListingHours()));
            }
        } else if (count == 1 && action.equals(team ? "close" : "remove")) {
            boolean live;
            synchronized (listing) {
                live = listing.visible(GameTime.millis());
                listing.withdraw();
            }
            if (live && team) Recruitment.publish(context.faction, GatewayEvent.RECRUITMENT_CLOSED, "");
            TL.RECRUIT_REMOVED.send(context.player);
        } else TL.RECRUIT_USAGE.send(context.player);
    }

    private void apply(CommandContext context, MemoryFPlayer player) {
        Faction expected = context instanceof MenuContext ? ((MenuContext) context).team : null;
        if (expected == null && context.argAsString(0).contains("#")) {
            RecruitmentPrompt prompt = reply(context, player);
            if (prompt == null) return;
            expected = prompt.getTeam();
        }
        Faction team = Factions.getInstance().getByTag(context.argAsString(0));
        if (!(team instanceof MemoryFaction) || (expected != null && team != expected) || !Recruitment.eligible(player, team)
                || !((MemoryFaction) team).getRecruitment().visible(GameTime.millis())) {
            TL.RECRUIT_FAILED.send(context.player);
            return;
        }
        List<String> answers = new ArrayList<>();
        if (context.args.size() > 1) {
            for (String answer : tail(context, 1).split("[|]", -1)) answers.add(answer.trim());
        }
        List<String> questions = AtlasConfig.getInstance().getRecruitment().getQuestions();
        if (questions.size() != answers.size()) {
            for (int i = 0; i < questions.size(); i++) {
                TL.RECRUIT_QUESTION.send(context.player, new Refactor("<number>", i + 1), new Refactor("<question>", questions.get(i)));
            }
            RecruitmentPrompt prompt = RecruitmentPrompt.answers(team);
            player.setRecruitmentPrompt(prompt);
            new AtlasMessage(TL.RECRUIT_ANSWER.toString(new Refactor("<tag>", prompt.getArgument())))
                    .suggest("/f apply " + prompt.getArgument() + " ").send(context.player);
        } else if (Recruitment.submit(player, (MemoryFaction) team, answers)) {
            player.setRecruitmentPrompt(null);
            TL.RECRUIT_SUBMITTED.send(context.player, new Refactor("<tag>", team.getTag()));
        } else TL.RECRUIT_FAILED.send(context.player);
    }

    private RecruitmentPrompt reply(CommandContext context, MemoryFPlayer player) {
        boolean note = requirements.permission == Permission.APPLICATIONS;
        int index = note ? 1 : 0;
        RecruitmentPrompt prompt = player.getRecruitmentPrompt();
        if (prompt != null && prompt.matches(context.argAsString(index), note)) {
            // Apply the normal command restrictions to the original name, without the selection suffix.
            context.args.set(index, prompt.getTarget());
            if (CommandRestrictions.allows(context, route)) return prompt;
        }
        TL.RECRUIT_UNAVAILABLE.send(context.player);
        return null;
    }

    private void applications(CommandContext context, String action, MemoryFPlayer player) {
        MenuContext menu = context instanceof MenuContext ? (MenuContext) context : null;
        Application selected = menu == null ? null : menu.selected;
        int count = context.args.size();
        if (action.equals("mine") && count == 1) {
            RecruitmentMenu.applications(context, this, action);
            return;
        }
        if (action.equals("withdraw") && count == 2) {
            Candidate candidate = player.getCandidate();
            Faction team = Factions.getInstance().getByTag(context.argAsString(1));
            long now = GameTime.millis();
            Application entry = team == null ? null : candidate.pending(Application.key(team), now);
            if (entry != null && (menu == null || selected == entry)
                    && candidate.review(entry, Status.WITHDRAWN, entry.getNote(), now)) {
                Recruitment.publish(team, GatewayEvent.APPLICATION_UPDATED, Status.WITHDRAWN.name());
                TL.RECRUIT_WITHDRAWN.send(context.player);
            } else TL.RECRUIT_UNAVAILABLE.send(context.player);
            return;
        }
        if (!Recruitment.manager(context)) {
            TL.RECRUIT_UNAVAILABLE.send(context.player);
            return;
        }
        if (action.isEmpty() || (action.equals("history") && count == 1)) {
            RecruitmentMenu.applications(context, this, action);
            return;
        }
        boolean note = action.equals("note");
        Status next = null;
        if (action.equals("accept")) next = Status.INVITED;
        if (action.equals("decline")) next = Status.DECLINED;
        if (action.equals("shortlist")) next = Status.SHORTLISTED;
        if (note ? count < 3 : next == null || count != 2) {
            TL.RECRUIT_APPLICATION_USAGE.send(context.player);
            return;
        }
        MemoryFPlayer target;
        if (note && context.argAsString(1).contains("#")) {
            RecruitmentPrompt prompt = reply(context, player);
            if (prompt == null) return;
            target = prompt.getApplicant();
            selected = prompt.getApplication();
            if (context.faction != prompt.getTeam() || !Recruitment.directory().tracked(target)
                    || !target.getRecruitmentName().equals(prompt.getTarget())) {
                TL.RECRUIT_UNAVAILABLE.send(context.player);
                return;
            }
        } else {
            target = menu != null ? menu.candidate
                    : Recruitment.directory().findApplicant(context.argAsString(1), context.faction, GameTime.millis());
        }
        if (target != null && Recruitment.decide(context, target, selected, next, note ? tail(context, 2) : null)) {
            if (note) player.setRecruitmentPrompt(null);
            TL.RECRUIT_REVIEWED.send(context.player);
        } else TL.RECRUIT_UNAVAILABLE.send(context.player);
    }

    private void moderate(CommandContext context, String action) {
        if (!Permission.RECRUIT_ADMIN.has(context.player)
                || !(action.equals("remove") || action.equals("block") || action.equals("unblock"))) {
            TL.RECRUIT_ADMIN_USAGE.send(context.player);
            return;
        }
        String type = context.argAsString(1);
        String name = context.argAsString(2);
        MemoryFPlayer player = type.equalsIgnoreCase("player") ? Recruitment.directory().findForModeration(name) : null;
        Faction faction = type.equalsIgnoreCase("faction") ? Factions.getInstance().getByTag(name) : null;
        if (player != null) {
            synchronized (player.getCandidate()) {
                if (action.equals("block")) player.getCandidate().withdrawAll();
                moderateListing(player.getCandidate().profile(), action);
            }
        } else if (faction instanceof MemoryFaction && faction.isNormal()) {
            if (moderateListing(((MemoryFaction) faction).getRecruitment(), action)) {
                Recruitment.publish(faction, GatewayEvent.RECRUITMENT_CLOSED, "");
            }
        } else {
            TL.RECRUIT_UNAVAILABLE.send(context.player);
            return;
        }
        TL.RECRUIT_MODERATED.send(context.player);
    }

    private static boolean moderateListing(Listing listing, String action) {
        synchronized (listing) {
            long now = GameTime.millis();
            boolean live = listing.visible(now);
            if (action.equals("remove")) listing.withdraw();
            else listing.moderate(action.equals("block"));
            return live && !listing.visible(now);
        }
    }

    private static String tail(CommandContext context, int index) {
        return String.join(" ", context.args.subList(index, context.args.size())).trim();
    }
}
