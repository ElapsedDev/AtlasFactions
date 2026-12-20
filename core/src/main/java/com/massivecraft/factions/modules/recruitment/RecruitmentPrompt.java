package com.massivecraft.factions.modules.recruitment;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.persist.MemoryFPlayer;
import lombok.Getter;

import java.util.concurrent.ThreadLocalRandom;

/** A suggested chat command runs later, outside the menu that selected its target. */
@Getter
public final class RecruitmentPrompt {

    private final RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
    private final Faction team;
    private final MemoryFPlayer applicant;
    private final Application application;
    private final String target;
    private final String argument;

    public static RecruitmentPrompt answers(Faction team) {
        return new RecruitmentPrompt(team, null, null);
    }

    public static RecruitmentPrompt note(Faction team, MemoryFPlayer applicant, Application application) {
        return new RecruitmentPrompt(team, applicant, application);
    }

    private RecruitmentPrompt(Faction team, MemoryFPlayer applicant, Application application) {
        this.team = team;
        this.applicant = applicant;
        this.application = application;
        target = applicant == null ? team.getTag() : applicant.getRecruitmentName();
        // Keep the selection in one command argument, even for imported tags containing spaces.
        String suffix = Long.toUnsignedString(ThreadLocalRandom.current().nextLong(), 36);
        argument = target.replaceAll("\\s+", "") + "#" + suffix;
    }

    public boolean matches(String argument, boolean note) {
        return this.argument.equals(argument) && note == (application != null)
                && rules == AtlasConfig.getInstance().getRecruitment();
    }
}
