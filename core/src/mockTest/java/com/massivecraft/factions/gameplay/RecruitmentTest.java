package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CmdRecruitment;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.BukkitMessageDispatcher;
import com.massivecraft.factions.message.MessageDispatcher;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Application.Status;
import com.massivecraft.factions.modules.recruitment.Candidate;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.modules.recruitment.Recruitment;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.chat.ComponentSerializer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecruitmentTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock guest;
    private MemoryFaction faction;
    private MemoryFPlayer applicant;
    private Candidate candidate;

    @BeforeEach
    void prepare() {
        leader = player("Alice", Permission.CREATE, Permission.MENU, Permission.INVITE, Permission.RECRUIT_MANAGE,
                Permission.RECRUIT, Permission.PROFILE, Permission.LFF, Permission.APPLICATIONS);
        guest = player("Bob", Permission.PROFILE, Permission.LFF, Permission.RECRUIT, Permission.APPLY,
                Permission.APPLICATIONS, Permission.JOIN);
        faction = (MemoryFaction) create(leader, "Ember");
        applicant = (MemoryFPlayer) member(guest);
        candidate = applicant.getCandidate();
    }

    private void open() {
        dispatch(leader, "recruit edit role Base Builder");
        dispatch(leader, "recruit open");
        assertTrue(faction.getRecruitment().visible(GameTime.millis()), () -> messages(leader));
        assertFalse(faction.getOpen());
    }

    private void apply() {
        dispatch(guest, "apply Ember Builder | Weekends");
        assertNotNull(pending(), () -> messages(guest));
    }

    private Application pending() {
        return candidate.pending(Application.key(faction), GameTime.millis());
    }

    private void publish() {
        dispatch(guest, "lff edit role Cannoner");
        dispatch(guest, "lff edit region EU");
        dispatch(guest, "lff publish");
        assertTrue(candidate.profile().visible(GameTime.millis()), () -> messages(guest));
    }

    private Menu menu(PlayerMock player) {
        Menu menu = Menu.getMenu(player);
        assertNotNull(menu, () -> messages(player));
        assertEquals(MenuType.RECRUITMENT, menu.getType());
        return menu;
    }

    private void click(PlayerMock player, int slot) {
        assertTrue(menu(player).execute(slot, null), "Slot " + slot);
        ticks(2);
    }

    private String suggestion(PlayerMock player, int slot) {
        BukkitMessageDispatcher original = new BukkitMessageDispatcher(plugin.getTaskScheduler());
        StringBuilder command = new StringBuilder();
        MessageDispatcher.install(new MessageDispatcher.Provider() {
            @Override
            public String plain(String text, Refactor... replacements) {
                return original.plain(text, replacements);
            }

            @Override
            public void send(CommandSender sender, String text, Refactor... replacements) {
                original.send(sender, text, replacements);
            }

            @Override
            public void send(CommandSender sender, AtlasMessage message) {
                if (sender != player) return;
                for (BaseComponent component : ComponentSerializer.parse(message.toJSONString())) {
                    ClickEvent event = component.getClickEvent();
                    if (event != null && event.getAction() == ClickEvent.Action.SUGGEST_COMMAND) {
                        command.append(event.getValue());
                        return;
                    }
                }
            }
        });
        try {
            click(player, slot);
        } finally {
            MessageDispatcher.install(original);
        }
        assertTrue(command.toString().startsWith("/f "), () -> "No suggestion for slot " + slot);
        return command.substring(3);
    }

    @Test
    void importedTagCannotBecomeAnAnswerForAnotherFaction() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.questions", List.of("Preferred role?"));
        AtlasConfig.getInstance().reload();
        open();
        MemoryFaction other = (MemoryFaction) Factions.getInstance().createFaction();
        other.setTag("Ember North");
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        assertTrue(other.getRecruitment().edit(rules, "role", "Grinder"));
        assertTrue(other.getRecruitment().publish(rules, GameTime.millis(), 0, 0));
        dispatch(guest, "recruit browse role Grinder");
        click(guest, 0);
        String prompt = suggestion(guest, 33);
        assertTrue(candidate.history().isEmpty(), "The tag suffix must never become an answer");
        assertTrue(prompt.startsWith("apply "), prompt);
        dispatch(guest, prompt + "Builder");
        assertNull(pending());
        Application submitted = candidate.pending(Application.key(other), GameTime.millis());
        assertNotNull(submitted, () -> messages(guest));
        assertEquals(List.of("Builder"), submitted.getAnswers());
        dispatch(guest, "applications mine");
        click(guest, 0);
        click(guest, 33);
        assertEquals(Status.WITHDRAWN, candidate.history().get(0).getStatus());
    }

    @Test
    void answeringAnOldPromptCannotApplyToANewOwnerOfTheTag() {
        open();
        dispatch(guest, "recruit");
        click(guest, 0);
        String prompt = suggestion(guest, 33);
        assertTrue(prompt.startsWith("apply "), prompt);
        reassignTag();
        dispatch(guest, prompt + "Builder | Daily");
        assertTrue(candidate.history().isEmpty());
    }

    @Test
    void instantApplicationRechecksTheSelectedTeamDuringCommandDispatch() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.questions", List.of());
        AtlasConfig.getInstance().reload();
        open();
        CmdRecruitment.MenuContext click = new CmdRecruitment.MenuContext(guest, null, null, faction);
        click.args.addAll(List.of("apply", faction.getTag()));
        reassignTag();
        plugin.getBaseCommand().execute(click);
        assertTrue(candidate.history().isEmpty());
        dispatch(guest, "apply Ember");
        assertEquals(1, candidate.history().size(), "A fresh typed command still targets the current team");
    }

    @Test
    void suggestedAnswersArePersonalAndExpireOnReload() {
        open();
        dispatch(guest, "recruit");
        click(guest, 0);
        String prompt = suggestion(guest, 33);
        PlayerMock other = player("Charlie", Permission.APPLY);
        dispatch(other, prompt + "Builder | Daily");
        assertTrue(((MemoryFPlayer) member(other)).getCandidate().history().isEmpty());
        AtlasConfig.getInstance().reload();
        dispatch(guest, prompt + "Builder | Daily");
        assertTrue(candidate.history().isEmpty());
        apply();
    }

    @Test
    void suggestedNoteRechecksRestrictionsAgainstTheOriginalName() {
        open();
        apply();
        dispatch(leader, "applications");
        click(leader, 0);
        String prompt = suggestion(leader, 34);
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            faction.setPermanent(true);
            Conf.permanentFactionMemberDenyCommands = Set.of("f applications note Bob ");
            dispatch(leader, prompt + "Private");
            assertEquals("", pending().getNote());
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void suggestedNoteCannotFollowAReplacementApplication() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.apply-cooldown-seconds", 0);
        AtlasConfig.getInstance().reload();
        open();
        apply();
        dispatch(leader, "applications");
        click(leader, 0);
        String prompt = suggestion(leader, 34);
        assertTrue(prompt.startsWith("applications note "), prompt);
        dispatch(guest, "applications withdraw Ember");
        apply();
        dispatch(leader, prompt + "Old review");
        assertEquals("", pending().getNote());
        dispatch(leader, "applications");
        click(leader, 0);
        dispatch(leader, suggestion(leader, 34) + "New review");
        assertEquals("New review", pending().getNote());
        dispatch(leader, prompt + "Old review");
        assertEquals("New review", pending().getNote());
    }

    @Test
    void suggestedNoteStaysWithTheSelectedApplicantWhenAnotherAccountUsesTheName() {
        open();
        PlayerMock previous = player("Previous", Permission.APPLY);
        dispatch(previous, "apply Ember Builder | Daily");
        MemoryFPlayer offline = (MemoryFPlayer) member(previous);
        previous.disconnect();
        offline.setName("Bob");
        dispatch(leader, "applications");
        click(leader, 0);
        String prompt = suggestion(leader, 34);
        assertTrue(prompt.startsWith("applications note "), prompt);
        apply();
        dispatch(leader, prompt + "Offline review");
        assertEquals("", pending().getNote());
        assertEquals("Offline review", offline.getCandidate().history().get(0).getNote());
        dispatch(leader, "applications note Bob Online review");
        assertEquals("Online review", pending().getNote());
    }

    @Test
    void disbandReleasesPendingSlotEvenWhenAnotherFactionReusesTheTag() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.max-pending", 1);
        AtlasConfig.getInstance().reload();
        open();
        apply();
        dispatch(leader, "applications shortlist Bob");
        Factions.getInstance().removeFaction(faction.getId());
        advance(Duration.ofMinutes(2));
        MemoryFaction replacement = (MemoryFaction) Factions.getInstance().createFaction();
        replacement.setTag("Ember");
        assertTrue(replacement.getRecruitment().edit(AtlasConfig.getInstance().getRecruitment(), "role", "PvPer"));
        assertTrue(replacement.getRecruitment().publish(AtlasConfig.getInstance().getRecruitment(), GameTime.millis(), 0, 0));
        assertTrue(Recruitment.directory().inbox(replacement, GameTime.millis()).isEmpty());
        dispatch(guest, "apply Ember PvPer | Daily");
        assertEquals(2, candidate.history().size());
        assertEquals(Status.WITHDRAWN, candidate.history().get(1).getStatus());
        assertEquals(Application.key(replacement), candidate.history().get(0).getTeam());
    }

    @Test
    void rebuildingTheInboxClosesOnlyApplicationsForTheOldFactionIdentity() {
        publish();
        open();
        apply();
        dispatch(leader, "applications note Bob Keep");
        faction.setFoundedDate(faction.getFoundedDate() + 1);
        advance(Duration.ofMinutes(2));
        apply();
        Application current = pending();
        Recruitment.directory().reconcile(Factions.getInstance());
        assertSame(current, pending());
        Application old = candidate.history().get(1);
        assertEquals(Status.WITHDRAWN, old.getStatus());
        assertEquals("Keep", old.getNote());
        assertTrue(candidate.profile().visible(GameTime.millis()));
    }

    @Test
    void standardInvitationResolvesOnlyTheMatchingApplicationAfterRosterChecks() {
        open();
        apply();
        dispatch(leader, "invite Bob");
        assertNotNull(pending());
        dispatch(leader, "roster add Bob");
        dispatch(leader, "invite Bob");
        assertTrue(faction.isInvited(applicant));
        assertEquals(Status.INVITED, candidate.history().get(0).getStatus());
        assertTrue(Recruitment.directory().inbox(faction, GameTime.millis()).isEmpty());
    }

    @Test
    void laterInvitesCannotChangeCapturedAuditRecordsOrDuplicateTheDecision() {
        open();
        apply();
        dispatch(leader, "roster add Bob");
        dispatch(leader, "applications accept Bob");
        Application decision = candidate.history().get(0);
        assertEquals(Status.INVITED, decision.getStatus());
        FactionRecords log = Records.getInstance().getAllRecords(faction);
        FactionRecords captured = log.snapshot();
        dispatch(leader, "invite Bob");
        assertEquals(1, log.getActions(FactionAction.INVITE).size());
        faction.deinvite(applicant);
        dispatch(leader, "invite Bob");
        assertEquals(2, log.getActions(FactionAction.INVITE).size());
        assertEquals(1, captured.getActions(FactionAction.INVITE).size());
        assertSame(decision, candidate.history().get(0));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void profilesAloneAllowDirectInvitationsWithNormalAccessAndRosterChecks(boolean useMenu) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.listings", false);
        AtlasConfig.getInstance().reload();
        publish();
        dispatch(leader, "recruit");
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "lff invite Bob");
        assertFalse(faction.isInvited(applicant));
        dispatch(leader, "roster add Bob");
        member(leader).setRole(Role.NORMAL);
        dispatch(leader, "lff invite Bob");
        assertFalse(faction.isInvited(applicant));
        member(leader).setRole(Role.LEADER);
        if (useMenu) {
            dispatch(leader, "lff");
            click(leader, 0);
            click(leader, 33);
        } else {
            dispatch(leader, "lff invite Bob");
        }
        assertTrue(faction.isInvited(applicant), () -> messages(leader));
        assertFalse(applicant.hasFaction());
    }

    @Test
    void disablingPlayerProfilesHidesDirectInvitationsButKeepsApplicationReview() {
        publish();
        open();
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.profiles", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "roster add Bob");
        dispatch(leader, "lff invite Bob");
        assertFalse(faction.isInvited(applicant));
        apply();
        dispatch(leader, "applications accept Bob");
        assertTrue(faction.isInvited(applicant));
        assertEquals(Status.INVITED, candidate.history().get(0).getStatus());
    }

    @Test
    void directoryInviteCompletesAShortlistedApplication() {
        publish();
        open();
        apply();
        dispatch(leader, "applications shortlist Bob");
        dispatch(leader, "applications note Bob Ready");
        dispatch(leader, "roster add Bob");
        dispatch(leader, "lff invite Bob");
        assertEquals("Ready", candidate.history().get(0).getNote());
        assertFalse(applicant.hasFaction());
        assertTrue(faction.isInvited(applicant));
        assertEquals(Status.INVITED, candidate.history().get(0).getStatus());
        assertTrue(Recruitment.directory().inbox(faction, GameTime.millis()).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"region, regions, EU, NA", "zone, time-zones, UTC+1, UTC",
            "schedule, schedules, Daily, Weekends", "experience, experience, Competitive, Casual"})
    void removedChoicesMustBeUpdatedBeforeEitherDraftCanPublish(String field, String key, String old, String replacement) {
        dispatch(guest, "lff edit role Cannoner");
        dispatch(leader, "recruit edit role PvPer");
        dispatch(guest, "lff edit " + field + " " + old);
        dispatch(leader, "recruit edit " + field + " " + old);
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment." + key, List.of(replacement));
        AtlasConfig.getInstance().reload();
        dispatch(guest, "lff publish");
        dispatch(leader, "recruit open");
        assertFalse(candidate.profile().visible(GameTime.millis()));
        assertFalse(faction.getRecruitment().visible(GameTime.millis()));
        assertTrue(candidate.profile().matches(field, old));
        assertTrue(faction.getRecruitment().matches(field, old));

        dispatch(guest, "lff edit " + field + " -");
        dispatch(leader, "recruit edit " + field + " " + replacement);
        dispatch(guest, "lff publish");
        dispatch(leader, "recruit open");
        assertTrue(candidate.profile().visible(GameTime.millis()));
        assertTrue(faction.getRecruitment().visible(GameTime.millis()));
    }

    @Test
    void shorterTextLimitAppliesWhenRepublishingAPreservedDraft() {
        dispatch(guest, "lff edit about Available daily");
        publish();
        dispatch(guest, "lff remove");
        advance(Duration.ofMinutes(6));
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.text-limit", 5);
        AtlasConfig.getInstance().reload();
        dispatch(guest, "lff publish");
        assertFalse(candidate.profile().visible(GameTime.millis()));
        assertEquals("Available daily", candidate.profile().getAbout());
        dispatch(guest, "lff edit about Daily");
        dispatch(guest, "lff publish");
        assertTrue(candidate.profile().visible(GameTime.millis()));
    }

    @Test
    void malformedRecruitmentSettingsKeepThePreviousConfiguration() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.enabled", false);
        AtlasConfig.getInstance().reload();
        RecruitmentSettings previous = AtlasConfig.getInstance().getRecruitment();
        assertFalse(previous.isEnabled());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.enabled", "false");
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getRecruitment());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.questions", "One question");
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getRecruitment());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.questions", List.of("First?", false));
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getRecruitment());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment", false);
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getRecruitment());
    }

    @Test
    void staleNameInAPrivateDraftDoesNotMaskAReusedNameOrReceiveModeration() {
        PlayerMock previous = player("Previous", Permission.LFF);
        dispatch(previous, "lff edit role Grinder");
        MemoryFPlayer stale = (MemoryFPlayer) member(previous);
        previous.disconnect();
        stale.setName("Bob");
        publish();
        open();
        apply();
        dispatch(leader, "profile Bob");
        assertTrue(menu(leader).getInventory().getItem(4).getItemMeta().getLore().toString().contains("Cannoner"));
        dispatch(leader, "applications shortlist Bob");
        assertEquals(Status.SHORTLISTED, pending().getStatus());
        PlayerMock staff = player("Staff", Permission.RECRUIT_ADMIN);
        dispatch(staff, "recruitadmin block player Bob");
        assertTrue(candidate.profile().isBlocked());
        assertFalse(stale.getCandidate().profile().isBlocked());
        guest.disconnect();
        dispatch(staff, "recruitadmin unblock player Bob");
        assertTrue(candidate.profile().isBlocked(), "An ambiguous offline name must not choose either UUID");
        dispatch(staff, "recruitadmin unblock player " + applicant.getId());
        assertFalse(candidate.profile().isBlocked());
    }

    @Test
    void replacementDuringReviewDispatchCannotReceiveAnEarlierDecision() {
        open();
        AtomicBoolean replace = new AtomicBoolean();
        MemoryFPlayer target = new MemoryFPlayer(guest.getUniqueId().toString()) {
            @Override
            public String getRecruitmentName() {
                // Simulate another region replacing the application after the menu's access check.
                if (replace.compareAndSet(true, false)) {
                    long now = GameTime.millis();
                    Candidate current = getCandidate();
                    Application first = current.history().get(0);
                    assertTrue(current.review(first, Status.WITHDRAWN, "", now));
                    assertTrue(current.submit(faction, AtlasConfig.getInstance().getRecruitment(),
                            List.of("Grinder", "Daily"), now));
                }
                return "Bob";
            }

            @Override
            public void remove() {
                throw new UnsupportedOperationException();
            }
        };
        assertTrue(Recruitment.submit(target, faction, List.of("Cannoner", "Daily")));
        advance(Duration.ofMinutes(2));
        dispatch(leader, "applications");
        click(leader, 0);
        replace.set(true);
        click(leader, 33);
        List<Application> history = target.getCandidate().history();
        assertEquals(2, history.size());
        assertEquals(Status.WITHDRAWN, history.get(1).getStatus());
        assertEquals(Status.PENDING, history.get(0).getStatus());
    }

    @Test
    void publicSearchOnlyShowsLiveOptInProfilesAndHonorsFiltersAndRetraction() {
        dispatch(guest, "lff edit about Private draft");
        dispatch(leader, "profile Bob");
        assertNull(Menu.getMenu(leader));
        publish();
        dispatch(leader, "lff browse region NA");
        assertFalse(menu(leader).execute(0, null));
        dispatch(leader, "lff browse role Cannoner");
        assertTrue(menu(leader).getInventory().getItem(0).getItemMeta().getDisplayName().contains("Bob"));
        click(leader, 0);
        assertTrue(menu(leader).getInventory().getItem(4).getItemMeta().getLore().toString().contains("Private draft"));
        dispatch(guest, "lff remove");
        menu(leader).menuUpdate().run();
        assertNull(Menu.getMenu(leader));
        dispatch(guest, "lff publish");
        assertFalse(candidate.profile().visible(GameTime.millis()));
        advance(Duration.ofMinutes(5));
        dispatch(guest, "lff publish");
        assertTrue(candidate.profile().visible(GameTime.millis()));
        advance(Duration.ofHours(72));
        assertTrue(Recruitment.directory().listed(GameTime.millis()).isEmpty());
    }

    @Test
    void profileStatisticsRequireConsentAndUseThePublishingPlayersCounters() {
        guest.setStatistic(Statistic.PLAYER_KILLS, 31);
        guest.setStatistic(Statistic.DEATHS, 4);
        publish();
        assertEquals(0, candidate.profile().getKills());
        dispatch(guest, "lff edit stats on");
        assertFalse(candidate.profile().visible(GameTime.millis()));
        advance(Duration.ofMinutes(6));
        dispatch(guest, "lff publish");
        assertEquals(31, candidate.profile().getKills());
        dispatch(leader, "profile Bob");
        assertTrue(menu(leader).getInventory().getItem(4).getItemMeta().getLore().toString().contains("7.75"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.statistics", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "profile Bob");
        assertFalse(menu(leader).getInventory().getItem(4).getItemMeta().getLore().toString().contains("7.75"));
    }

    @Test
    void editorAndDashboardRecheckAccessOnTheDelayedClick() {
        dispatch(leader, "menu");
        assertTrue(Menu.getMenu(leader).execute(34, null));
        ticks(2);
        click(leader, 28);
        click(leader, 10);
        click(leader, 0);
        assertEquals(List.of("Cannoner"), faction.getRecruitment().getRoles());
        assertTrue(menu(leader).execute(29, null));
        member(leader).setRole(Role.NORMAL);
        ticks(2);
        assertFalse(faction.getRecruitment().visible(GameTime.millis()));
        assertNull(Menu.getMenu(leader));
    }

    @Test
    void approvalUsesExistingInviteRulesAndJoiningClearsAllListings() {
        publish();
        open();
        apply();
        dispatch(leader, "applications accept Bob");
        assertNotNull(pending());
        assertFalse(faction.isInvited(applicant));
        dispatch(leader, "roster add Bob");
        faction.ban(applicant, member(leader));
        dispatch(leader, "applications accept Bob");
        assertNotNull(pending());
        faction.unban(applicant);
        dispatch(leader, "applications accept Bob");
        assertTrue(faction.isInvited(applicant), () -> messages(leader));
        assertFalse(applicant.hasFaction());
        assertEquals(Status.INVITED, candidate.history().get(0).getStatus());
        dispatch(guest, "join Ember");
        assertSame(faction, applicant.getFaction());
        assertFalse(candidate.profile().visible(GameTime.millis()));
        applicant.resetFactionData();
        assertFalse(candidate.profile().visible(GameTime.millis()));
    }

    @Test
    void answersAreRequiredAndRecruiterNotesNeverAppearInMine() {
        open();
        dispatch(guest, "apply Ember");
        assertTrue(messages(guest).contains("Which role"));
        dispatch(guest, "apply Ember Invalid &c | text");
        assertNull(pending());
        apply();
        dispatch(leader, "applications shortlist Bob");
        dispatch(leader, "applications note Bob Confidential");
        assertEquals(Status.SHORTLISTED, pending().getStatus());
        assertEquals("Confidential", pending().getNote());
        dispatch(guest, "applications mine");
        click(guest, 0);
        assertFalse(menu(guest).getInventory().getItem(15).toString().contains("Confidential"));
        dispatch(leader, "applications");
        click(leader, 0);
        assertTrue(menu(leader).getInventory().getItem(15).getItemMeta().getLore().toString().contains("Confidential"));
        assertTrue(menu(leader).execute(33, null));
        dispatch(guest, "applications withdraw Ember");
        ticks(2);
        assertEquals(Status.WITHDRAWN, candidate.history().get(0).getStatus());
        assertNull(Menu.getMenu(leader));
    }

    @Test
    void inboxClickCannotDeclineAReplacementAndClosedHistoryIsStatusOnly() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.apply-cooldown-seconds", 0);
        AtlasConfig.getInstance().reload();
        open();
        apply();
        dispatch(leader, "applications note Bob Confidential");
        dispatch(leader, "applications");
        click(leader, 0);
        assertTrue(menu(leader).execute(33, null));
        dispatch(guest, "applications withdraw Ember");
        apply();
        ticks(2);
        assertEquals(Status.PENDING, pending().getStatus());
        dispatch(leader, "applications history");
        String card = menu(leader).getInventory().getItem(0).getItemMeta().getDisplayName()
                + menu(leader).getInventory().getItem(0).getItemMeta().getLore();
        assertTrue(card.contains("Withdrawn"), card);
        assertFalse(card.contains("Confidential") || card.contains("Weekends"));
        assertFalse(menu(leader).execute(0, null));
        member(leader).setRole(Role.NORMAL);
        menu(leader).menuUpdate().run();
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "menu");
        assertTrue(Menu.getMenu(leader).execute(35, null));
        ticks(2);
        assertFalse(menu(leader).execute(0, null));
    }

    @Test
    void applicationMenuPromptsForAnswersAndSupportsQuestionFreeSubmissions() {
        open();
        dispatch(guest, "recruit browse role Base Builder");
        click(guest, 0);
        click(guest, 33);
        assertTrue(messages(guest).contains("Which role"));
        assertNull(pending());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.questions", List.of());
        AtlasConfig.getInstance().reload();
        dispatch(guest, "recruit");
        click(guest, 0);
        click(guest, 33);
        assertNotNull(pending());
        assertTrue(pending().getQuestions().isEmpty());
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.applications", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "applications decline Bob");
        assertNotNull(pending());
        dispatch(guest, "recruit");
        click(guest, 0);
        assertFalse(menu(guest).execute(33, null));
    }

    @Test
    void newMembershipWithdrawsPendingApplicationsAndOldDecisionsCannotFollowThePlayer() {
        open();
        apply();
        applicant.setFaction(Factions.getInstance().createFaction(), true);
        applicant.resetFactionData();
        assertNull(pending());
        dispatch(leader, "applications decline Bob");
        assertEquals(Status.WITHDRAWN, candidate.history().get(0).getStatus());
        assertTrue(Recruitment.directory().inbox(faction, GameTime.millis()).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void repeatedUnblockPreservesLiveListingAndOriginalDeadline(boolean team) {
        PlayerMock staff = player("Staff", Permission.RECRUIT_ADMIN);
        String target = team ? "faction Ember" : "player Bob";
        if (team) open();
        else publish();
        Listing listing = team ? faction.getRecruitment() : candidate.profile();
        long deadline = listing.getExpires();
        dispatch(staff, "recruitadmin unblock " + target);
        assertTrue(listing.visible(GameTime.millis()));
        assertEquals(deadline, listing.getExpires());

        dispatch(staff, "recruitadmin remove " + target);
        assertFalse(listing.visible(GameTime.millis()));
        assertFalse(listing.isBlocked());
        dispatch(staff, "recruitadmin block " + target);
        assertTrue(listing.isBlocked());
        dispatch(staff, "recruitadmin unblock " + target);
        assertFalse(listing.isBlocked());
        assertFalse(listing.visible(GameTime.millis()));
    }

    @Test
    void moderationCannotBeBypassedByEditingOrWithdrawing() {
        publish();
        dispatch(leader, "recruitadmin block player Bob");
        assertTrue(candidate.profile().visible(GameTime.millis()));
        PlayerMock staff = player("Staff", Permission.RECRUIT_ADMIN);
        dispatch(staff, "recruitadmin block player Bob");
        dispatch(staff, "recruitadmin remove player Bob");
        advance(Duration.ofMinutes(10));
        dispatch(guest, "lff edit region NA");
        dispatch(guest, "lff publish");
        assertEquals("EU", candidate.profile().getRegion());
        assertFalse(candidate.profile().visible(GameTime.millis()));
        dispatch(staff, "recruitadmin unblock player Bob");
        assertFalse(candidate.profile().visible(GameTime.millis()));
        dispatch(guest, "lff publish");
        assertTrue(candidate.profile().visible(GameTime.millis()));
    }

    @Test
    void expiredApplicationsCannotBeAcceptedAndDoNotTakeUpInboxSpace() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.inbox-limit", 1);
        AtlasConfig.getInstance().reload();
        open();
        apply();
        PlayerMock other = player("Charlie", Permission.APPLY);
        dispatch(other, "apply Ember Builder | Daily");
        assertTrue(((MemoryFPlayer) member(other)).getCandidate().history().isEmpty());
        advance(Duration.ofHours(48));
        dispatch(leader, "applications shortlist Bob");
        assertEquals(Status.EXPIRED, candidate.history().get(0).state(GameTime.millis()));
        dispatch(other, "apply Ember Builder | Daily");
        assertEquals(List.of(member(other)), Recruitment.directory().inbox(faction, GameTime.millis()));
    }

    @Test
    void leavingReviewBeforeTheNextTickDiscardsAnExtraClickFromTheOldView() {
        open();
        apply();
        dispatch(leader, "applications");
        click(leader, 0);
        assertTrue(menu(leader).execute(31, null));
        assertTrue(menu(leader).execute(33, null));
        ticks(2);
        assertNotNull(pending());
        click(leader, 0);
        click(leader, 33);
        assertEquals(Status.DECLINED, candidate.history().get(0).getStatus());
    }

    @Test
    void joiningAfterTheDeadlineKeepsAnExpiredDecision() {
        open();
        apply();
        advance(Duration.ofHours(49));
        assertEquals(Status.EXPIRED, candidate.history().get(0).state(GameTime.millis()));
        applicant.setFaction(Factions.getInstance().createFaction(), false);
        assertEquals(Status.EXPIRED, candidate.history().get(0).state(GameTime.millis()));
    }

    @Test
    void directoryAndApprovalRespectPermanentFactionInvitationRestrictions() {
        publish();
        open();
        apply();
        dispatch(leader, "roster add Bob");
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            faction.setPermanent(true);
            Conf.permanentFactionMemberDenyCommands = Set.of("f invite Bob");
            dispatch(leader, "lff invite Bob");
            dispatch(leader, "applications accept Bob");
            assertFalse(faction.isInvited(applicant));
            assertNotNull(pending());
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
        dispatch(leader, "applications accept Bob");
        assertTrue(faction.isInvited(applicant));
    }

    @Test
    void delayedApplicationCannotFollowAReassignedFactionTag() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.questions", List.of());
        AtlasConfig.getInstance().reload();
        open();
        dispatch(guest, "recruit");
        click(guest, 0);
        assertTrue(menu(guest).execute(33, null));
        reassignTag();
        ticks(2);
        assertTrue(candidate.history().isEmpty());
    }

    private void reassignTag() {
        faction.setTag("River");
        MemoryFaction replacement = (MemoryFaction) Factions.getInstance().createFaction();
        replacement.setTag("Ember");
        assertSame(replacement, Factions.getInstance().getByTag("Ember"));
        assertTrue(replacement.getRecruitment().edit(AtlasConfig.getInstance().getRecruitment(), "role", "PvPer"));
        assertTrue(replacement.getRecruitment().publish(AtlasConfig.getInstance().getRecruitment(), GameTime.millis(), 0, 0));
    }

    @Test
    void concurrentSubmissionsCannotDuplicateAnApplication() throws Exception {
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.apply-cooldown-seconds", 0);
        AtlasConfig.getInstance().reload();
        open();
        List<String> answers = List.of("Builder", "Daily");
        long now = GameTime.millis();
        CompletableFuture<Boolean> first = CompletableFuture.supplyAsync(() ->
                candidate.submit(faction, AtlasConfig.getInstance().getRecruitment(), answers, now));
        boolean second = candidate.submit(faction, AtlasConfig.getInstance().getRecruitment(), answers, now);
        assertTrue(first.get(5, TimeUnit.SECONDS) ^ second);
        assertEquals(1, candidate.history().size());
    }

    @Test
    void disablingRecruitmentHidesListingsAndClosesExistingViewsWithoutErasingDrafts() {
        publish();
        open();
        ClipPlaceholderAPIManager placeholders = new ClipPlaceholderAPIManager();
        assertEquals("true", placeholders.onRequest(guest, "player_lff"));
        assertEquals("true", placeholders.onRequest(leader, "faction_recruiting"));
        dispatch(leader, "profile Bob");
        ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.enabled", false);
        AtlasConfig.getInstance().reload();
        menu(leader).menuUpdate().run();
        assertNull(Menu.getMenu(leader));
        assertEquals("", placeholders.onRequest(guest, "player_lff"));
        dispatch(guest, "apply Ember Builder | Daily");
        assertTrue(candidate.history().isEmpty());
        assertEquals("EU", candidate.profile().getRegion());
    }
}
