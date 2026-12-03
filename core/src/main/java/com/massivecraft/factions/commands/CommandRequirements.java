package com.massivecraft.factions.commands;

import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CommandRequirements {

    // Permission required to execute command
    public Permission permission;

    // Must be player
    public boolean playerOnly;
    // Must be member of faction
    public boolean memberOnly;

    // Must be atleast this role
    public Role role;

    // PermissableAction check if the player has allow for this before checking the role
    public PermissableAction action;

    // Commodore stuffs
    public Class<? extends BrigadierProvider> brigadier;

    // Edge case handling
    public boolean errorOnManyArgs;
    public boolean disableOnLock;

    private CommandRequirements(Permission permission, boolean playerOnly, boolean memberOnly, Role role, PermissableAction action, Class<? extends BrigadierProvider> brigadier) {
        this.permission = permission;
        this.playerOnly = playerOnly;
        this.memberOnly = memberOnly;
        this.role = role;
        this.action = action;
        this.brigadier = brigadier;
    }

    public boolean computeRequirements(CommandContext context, boolean informIfNot) {
        // Did not modify CommandRequirements return true
        if (permission == null) {
            return true;
        }

        if (context.player != null) {
            // Is Player

            if (!context.fPlayer.hasFaction() && memberOnly) {
                if (informIfNot) TL.GENERIC_MEMBERONLY.send(context.player);
                return false;
            }

            if (context.player.isOp() || context.fPlayer.isAdminBypassing()) return true;

            // Permissable Action provided compute that before role
            if (action != null) {
                if(context.fPlayer.isAdminBypassing()) return true;
                if (context.fPlayer.getRole() == Role.LEADER) return true;
                Access access = context.faction.getAccess(context.fPlayer, action);
                if (access == Access.DENY) {
                    if (informIfNot) TL.GENERIC_FPERM_NOPERMISSION.send(context.player, new Refactor("<action>", action.getName()));
                    return false;
                }

                if (access != Access.ALLOW) {
                    // They have undefined assert their role
                    if (role != null && !context.fPlayer.getRole().isAtLeast(role)) {
                        // They do not fullfill the role
                        if (informIfNot) TL.GENERIC_YOUMUSTBE.send(context.player, new Refactor("<role>", role.nicename));
                        return false;
                    }
                }
                // They have been explicitly allowed
                return true;
            } else {

                if (!PermissionHook.getInstance().hasPermission(context.sender, permission.node, informIfNot)) return false;

                if ((role != null && !context.fPlayer.getRole().isAtLeast(role)) && informIfNot) {
                    TL.GENERIC_YOUMUSTBE.send(context.player, new Refactor("<role>", role.nicename));
                }
                return role == null || context.fPlayer.getRole().isAtLeast(role);
            }
        } else {

            if (playerOnly) {
                if (informIfNot) TL.GENERIC_PLAYERONLY.send(context.sender);
                return false;
            }

            return context.sender.hasPermission(permission.node);
        }
    }

    public static class Builder {

        private Permission permission;

        private boolean playerOnly = false;
        private boolean memberOnly = false;

        private Role role = null;
        private PermissableAction action;

        private Class<? extends BrigadierProvider> brigadier;

        private boolean errorOnManyArgs = true;
        private boolean disableOnLock = true;

        public Builder(Permission permission) {
            this.permission = permission;
        }

        public Builder playerOnly() {
            playerOnly = true;
            return this;
        }

        public Builder memberOnly() {
            playerOnly = true;
            memberOnly = true;
            return this;
        }

        public Builder withRole(Role role) {
            this.role = role;
            return this;
        }

        public Builder withAction(PermissableAction action) {
            this.action = action;
            return this;
        }

//        public Builder brigadier(Class<? extends BrigadierProvider> brigadier) {
//            this.brigadier = brigadier;
//            return this;
//        }

        public CommandRequirements build() {
            CommandRequirements requirements = new CommandRequirements(permission, playerOnly, memberOnly, role, action, brigadier);
            requirements.errorOnManyArgs = errorOnManyArgs;
            requirements.disableOnLock = disableOnLock;
            return requirements;
        }

        public Builder noErrorOnManyArgs() {
            errorOnManyArgs = false;
            return this;
        }

        public Builder noDisableOnLock() {
            disableOnLock = false;
            return this;
        }

    }

}
