package com.massivecraft.factions.modules.missions;

import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class Mission {

    private int requiredAmount, currentStatus, points;
    private String id;
    private MissionType type;

    private ItemStack itemStack;
    private EntityType entityType;

    private List<String> commands;

    public Mission(MissionType type, int requiredAmount, List<String> commands, String id) {
        this.type = type;
        this.requiredAmount = requiredAmount;
        this.commands = commands;
        this.id = id;
    }

    public Mission(MissionType type, int requiredAmount, ItemStack itemStack, List<String> commands, String id) {
        this.type = type;
        this.requiredAmount = requiredAmount;
        this.itemStack = itemStack;
        this.commands = commands;
        this.id = id;
    }

    public Mission(MissionType type, int requiredAmount, EntityType entityType, List<String> commands, String id) {
        this.type = type;
        this.requiredAmount = requiredAmount;
        this.entityType = entityType;
        this.commands = commands;
        this.id = id;
    }

    public Mission copy() {
        Mission copy = new Mission(type, requiredAmount, commands == null ? null : new ArrayList<>(commands), id);
        copy.currentStatus = currentStatus;
        copy.points = points;
        copy.itemStack = itemStack == null ? null : itemStack.clone();
        copy.entityType = entityType;
        return copy;
    }

    public void increment(int amount) {
        this.currentStatus += amount;
    }

    public int getRequiredAmount() {
        return requiredAmount;
    }

    public void setRequiredAmount(int requiredAmount) {
        this.requiredAmount = requiredAmount;
    }

    public int getCurrentStatus() {
        return currentStatus;
    }

    public void setCurrentStatus(int currentStatus) {
        this.currentStatus = currentStatus;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public MissionType getType() {
        return type;
    }

    public void setType(MissionType type) {
        this.type = type;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public void setEntityType(EntityType entityType) {
        this.entityType = entityType;
    }

    public List<String> getCommands() {
        return commands;
    }

    public void setCommands(List<String> commands) {
        this.commands = commands;
    }

}
