package com.massivecraft.factions.util;

import lombok.experimental.UtilityClass;
import org.bukkit.entity.Player;

@UtilityClass
public class EXPUtility {

    public void addEXP(long amount, Player player) {
        exp((player.getTotalExperience() + amount), player);
    }

    public void removeEXP(int amount, Player player) {
        exp((player.getTotalExperience() + -amount), player);
    }

    private void exp(long total, Player player) {
        player.setTotalExperience((int) total);
        player.setLevel(0);
        player.setExp(0);
        for (; total > player.getExpToLevel(); ) { // TestBoard with "while"?
            total -= player.getExpToLevel();
            player.setLevel(player.getLevel() + 1);
        }
        float xp = (float) total / (float) player.getExpToLevel();
        player.setExp(xp);
    }

    public void setTotalExperience(Player player, long exp) {
        player.setExp(0.0F);
        player.setLevel(0);
        player.setTotalExperience(0);

        long amount = exp;

        while (amount > 0) {
            int expToLevel = getExpAtLevel(player.getLevel());

            amount -= expToLevel;

            if (amount >= 0) {
                player.giveExp(expToLevel);
            } else {
                amount += expToLevel;
                player.giveExp((int) amount);
                amount = 0;
            }
        }
    }

    public int getTotalExperience(Player player) {
        int exp = Math.round(getExpAtLevel(player.getLevel()) * player.getExp());
        int currentLevel = player.getLevel();

        while (currentLevel > 0) {
            currentLevel--;
            exp += getExpAtLevel(currentLevel);
        }

        if (exp < 0) {
            exp = Integer.MAX_VALUE;
        }

        return exp;
    }

    public static int getExpAtLevel(int level) {
        if (level <= 15) {
            return 2 * level + 7;
        } else {
            return level >= 16 && level <= 30 ? 5 * level - 38 : 9 * level - 158;
        }
    }

}
