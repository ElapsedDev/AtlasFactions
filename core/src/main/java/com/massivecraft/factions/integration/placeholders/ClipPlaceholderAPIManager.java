package com.massivecraft.factions.integration.placeholders;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.modules.competition.TopHistory;
import com.massivecraft.factions.modules.progression.AchievementHistory;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class ClipPlaceholderAPIManager implements PlaceholderResolver {

    @Override
    public String getIdentifier() {
        return "factionsuuid";
    }

    @Override
    public String getAuthor() {
        return "drtshock";
    }

    @Override
    public String getVersion() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        return plugin == null ? "unknown" : plugin.getDescription().getVersion();
    }

    public boolean persist() {
        return true;
    }

    public boolean canRegister() {
        return true;
    }

    @Override
    public String resolveRelational(Player first, Player second, String placeholder) {
        return onPlaceholderRequest(first, second, placeholder);
    }

    public String onPlaceholderRequest(Player first, Player second, String placeholder) {

        if (first == null || second == null || placeholder == null) return "";

        FPlayer firstFPlayer = FPlayers.getInstance().getByPlayer(first);
        FPlayer secondFPlayer = FPlayers.getInstance().getByPlayer(second);

        if (firstFPlayer == null || secondFPlayer == null) return "";

        switch (placeholder) {
            case "relation":
                String relationName = firstFPlayer.getRelationTo(secondFPlayer).nicename;
                return relationName == null ? "" : relationName;
            case "relation_color":
                ChatColor color = firstFPlayer.getColorTo(secondFPlayer);
                return color == null ? "" : color.toString();
            case "ftop_place":
                if (!AtlasConfig.getInstance().getFactionTop().isEnabled() || !firstFPlayer.hasFaction()) return "0";

                FactionValue factionValue = ValueData.get(firstFPlayer.getFactionId());
                return factionValue == null ? "0" : String.valueOf(factionValue.getPosition());
            default:
                return null;
        }
    }

    @Override
    public String resolve(OfflinePlayer offlinePlayer, String placeholder) {
        return onRequest(offlinePlayer, placeholder);
    }

    public String onRequest(OfflinePlayer offlinePlayer, String placeholder) {

        if (offlinePlayer == null || placeholder == null) return "";

        Player player = offlinePlayer.getPlayer();
        if (player == null) return "";

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        if (fPlayer == null) return "";

        Faction faction = fPlayer.getFaction();
        if (faction == null) return "";

        switch (placeholder) {
            case "player_lff":
                if (!AtlasConfig.getInstance().getRecruitment().playersEnabled()) return "";
                return Boolean.toString(!fPlayer.hasFaction() && fPlayer instanceof MemoryFPlayer
                        && ((MemoryFPlayer) fPlayer).getCandidate().profile().visible(GameTime.millis()));
            case "faction_recruiting":
                if (!AtlasConfig.getInstance().getRecruitment().factionsEnabled()) return "";
                return Boolean.toString(faction instanceof MemoryFaction && faction.isNormal()
                        && ((MemoryFaction) faction).getRecruitment().visible(GameTime.millis()));
        }
        if (placeholder.startsWith("faction_top_") && faction instanceof MemoryFaction) {
            FactionTopSettings rules = AtlasConfig.getInstance().getFactionTop();
            if (!rules.isEnabled() || !rules.isHistoryEnabled()) return "";
            TopHistory.Summary summary = ((MemoryFaction) faction).getTopHistory().summary(rules.getMaxGapSeconds());
            if (summary == null) return "";
            switch (placeholder) {
                case "faction_top_peak": return Long.toString(summary.getPeak());
                case "faction_top_lead_minutes": return Long.toString(summary.getLeadMillis() / 60000);
                case "faction_top_hour": return summary.getHour() == null ? "" : summary.getHour().toString();
                case "faction_top_day": return summary.getDay() == null ? "" : summary.getDay().toString();
                case "faction_top_movement": return summary.getMovement() == null ? "" : summary.getMovement().toString();
            }
        }

        if (placeholder.startsWith("faction_value_")) {
            return resolveFactionValue(faction, placeholder);
        }

        if (placeholder.startsWith("faction_position_")) {
            return resolveFactionPosition(placeholder);
        }

        switch (placeholder) {
            case "faction_level":
            case "faction_xp":
            case "faction_xp_remaining":
            case "player_faction_xp":
            case "faction_achievements_total":
            case "faction_achievements_completed":
            case "faction_perks_active":
            case "faction_perks_slots":
            case "faction_quests_total":
            case "faction_quests_completed":
                return progression(faction, fPlayer, placeholder);
            case "grace":
                return AtlasConfig.getInstance().getFaction().isGrace() ? "&aEnabled" : "&cDisabled";
            case "chat_mode":
                return fPlayer.getChatMode().nicename.toString();
            case "player_in_faction":
                return fPlayer.hasFaction() ? "Yes" : "No";
            case "player_lastseen":
                String humanized = DurationFormatUtils.formatDurationWords(
                        System.currentTimeMillis() - fPlayer.getLastLoginTime(),
                        true,
                        true
                ) + TL.COMMAND_STATUS_AGOSUFFIX;
                return fPlayer.isOnline()
                        ? ChatColor.GREEN + TL.COMMAND_STATUS_ONLINE.toString()
                        : (System.currentTimeMillis() - fPlayer.getLastLoginTime() < 432000000
                        ? ChatColor.YELLOW + humanized
                        : ChatColor.RED + humanized);
            case "player_power_current":
                return String.valueOf(fPlayer.getPowerRounded());
            case "player_power_max":
                return String.valueOf(fPlayer.getPowerMaxRounded());
            case "player_kills":
                return String.valueOf(fPlayer.getKills());
            case "player_is_leader":
                return fPlayer.getRole() == Role.LEADER ? "Yes" : "No";
            case "player_deaths":
                return String.valueOf(fPlayer.getDeaths());
            case "player_role_prefix":
                return String.valueOf(fPlayer.getRolePrefix());
            case "faction_member_limit":
                return String.valueOf(Conf.factionMemberLimit);
            case "player_role_name":
                return fPlayer.hasFaction() ? fPlayer.getRole().nicename : "";
            case "player_role":
                return fPlayer.hasFaction() ? fPlayer.getRole().getPrefix() : "";
            case "faction_name":
                return fPlayer.hasFaction() ? faction.getTag() : TL.NOFACTION_PREFIX.toString();
            case "faction_power_current":
                return String.valueOf(faction.getPowerRounded());
            case "faction_power_max":
                return String.valueOf(faction.getPowerMaxRounded());
            case "faction_description":
                return faction.getDescription();
            case "faction_claims":
                return String.valueOf(faction.getAllClaims().size());
            case "faction_founded":
                return TL.sdf.format(faction.getFoundedDate());
            case "faction_open_status":
                return faction.getOpen()
                        ? TL.COMMAND_SHOW_UNINVITED.toString()
                        : TL.COMMAND_SHOW_INVITATION.toString();
            case "faction_power_boost":
                double powerBoost = faction.getPowerBoost();
                return powerBoost == 0.0
                        ? ""
                        : (powerBoost > 0.0
                        ? TL.COMMAND_SHOW_BONUS.toString()
                        : TL.COMMAND_SHOW_PENALTY.toString() + powerBoost + ")");
            case "faction_leader":
                FPlayer factionAdmin = faction.getFPlayerAdmin();
                if (factionAdmin == null || factionAdmin.getName() == null) return "Server";

                String adminName = factionAdmin.getName();
                return adminName.substring(0, adminName.length() > 14 ? 13 : adminName.length());
            case "faction_warps":
                return String.valueOf(faction.getWarps().size());
            case "faction_raidable":
                boolean raid = AtlasConfig.getInstance().getFaction().isRaidable()
                        && faction.getLandRounded() >= faction.getPowerRounded();
                return raid ? TL.RAIDABLE_TRUE.toString() : TL.RAIDABLE_FALSE.toString();
            case "faction_home_world":
                return faction.hasHome() && faction.getHome().getWorld() != null
                        ? faction.getHome().getWorld().getName()
                        : "";
            case "faction_home_x":
                return faction.hasHome() ? String.valueOf(faction.getHome().getBlockX()) : "";
            case "faction_home_y":
                return faction.hasHome() ? String.valueOf(faction.getHome().getBlockY()) : "";
            case "faction_home_z":
                return faction.hasHome() ? String.valueOf(faction.getHome().getBlockZ()) : "";
            case "faction_bank_balance_human":
                return faction.getBalance() == 0
                        ? TL.ECON_OFF.toString(new Refactor("<value>", "balance"))
                        : String.valueOf(MathUtility.format((long) faction.getBalance()));
            case "faction_bank_balance":
                return faction.getBalance() == 0
                        ? TL.ECON_OFF.toString(new Refactor("<value>", "balance"))
                        : TL.ECON_FORMAT.toString().format(String.valueOf(faction.getBalance()));
            case "faction_allies":
                return String.valueOf(faction.getRelationCount(Relation.ALLY));
            case "faction_enemies":
                return String.valueOf(faction.getRelationCount(Relation.ENEMY));
            case "faction_truces":
                return String.valueOf(faction.getRelationCount(Relation.TRUCE));
            case "faction_online":
                return String.valueOf(faction.getOnlinePlayers().size());
            case "faction_offline":
                return String.valueOf(faction.getFPlayers().size() - faction.getOnlinePlayers().size());
            case "faction_size":
                return String.valueOf(faction.getFPlayers().size());
            case "faction_kills":
                return String.valueOf(faction.getKills());
            case "faction_deaths":
                return String.valueOf(faction.getDeaths());
            case "faction_tnt_balance":
                return String.valueOf(faction.getTNT());
            case "faction_name_at_location":
                Faction factionAtLocation = Board.getInstance()
                        .getFactionAt(new FLocation(player.getLocation()));
                return factionAtLocation == null
                        ? Factions.getInstance().getWilderness().getTag()
                        : factionAtLocation.getTag();
            default:
                return null;
        }
    }

    private String progression(Faction faction, FPlayer member, String placeholder) {
        ProgressionSettings rules = AtlasConfig.getInstance().getFaction().getProgression();
        if (!rules.enabled() || !faction.isNormal() || !(faction instanceof MemoryFaction)
                || (member.isAlt() && !rules.isIncludeAlts())) return "0";
        FactionProgress progress = ((MemoryFaction) faction).getProgress();
        switch (placeholder) {
            case "faction_level": return Integer.toString(progress.level(rules));
            case "faction_achievements_total":
                return Integer.toString(progress.view(rules, null, GameTime.millis()).getAchievements().size());
            case "faction_achievements_completed":
                return Long.toString(progress.view(rules, null, GameTime.millis()).getAchievements().stream()
                        .filter(AchievementHistory.Entry::isComplete).count());
            case "faction_perks_slots":
                return Integer.toString(rules.getRewards().slotsAt(progress.level(rules)));
            case "faction_perks_active":
                PerkSelection.View perks = progress.view(rules, null, GameTime.millis()).getPerks();
                return perks == null ? "0" : Long.toString(perks.getChoices().stream()
                        .filter(PerkSelection.Choice::isActive).count());
            case "player_faction_xp": return Long.toString(progress.memberXp(rules, member.getId()));
            case "faction_quests_total": return rules.isQuestsEnabled() ? Integer.toString(rules.getQuests().size()) : "0";
            case "faction_quests_completed":
                return Long.toString(progress.view(rules, null, GameTime.millis()).getObjectives().stream()
                        .filter(FactionProgress.Objective::isComplete).count());
            default:
                long xp = progress.totalXp(rules);
                if ("faction_xp".equals(placeholder)) return Long.toString(xp);
                int level = rules.level(xp);
                if (!rules.isLevelsEnabled() || level == rules.getLevels().size()) return "0";
                return Long.toString(rules.getLevels().get(level).getXp() - xp);
        }
    }

    private String resolveFactionValue(Faction faction, String placeholder) {
        String[] parts = placeholder.split("_");
        if (parts.length != 3 && parts.length != 4) return null;

        FactionValue factionValue = AtlasConfig.getInstance().getFactionTop().isEnabled()
                ? ValueData.get(faction.getId()) : null;
        if ("faction_value_verified".equals(placeholder)) {
            return Boolean.toString(factionValue != null && factionValue.isVerified());
        }
        if (factionValue == null) return "0";

        String valueType = parts[parts.length - 1];
        switch (valueType) {
            case "spawner":
                return String.valueOf(factionValue.getSpawnerTotal());
            case "block":
                return String.valueOf(factionValue.getBlockTotal());
            case "item":
                return String.valueOf(factionValue.getItemTotal());
            case "total":
                return String.valueOf(factionValue.isScanIncomplete()
                        ? factionValue.getLastCheckValue() : factionValue.getTotal());
            default:
                return null;
        }
    }

    private String resolveFactionPosition(String placeholder) {
        String[] parts = placeholder.split("_");
        if (parts.length != 3) return null;

        try {
            int place = Integer.parseInt(parts[2]);
            if (place < 1 || !AtlasConfig.getInstance().getFactionTop().isEnabled()) return "N/A";

            String factionTag = ValueData.getPosition(place);
            return factionTag == null ? "N/A" : factionTag;
        } catch (NumberFormatException ignored) {
            return "N/A";
        }
    }
}
