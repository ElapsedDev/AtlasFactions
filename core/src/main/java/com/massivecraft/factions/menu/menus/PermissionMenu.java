package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionPermissionAction;
import com.massivecraft.factions.util.ItemBuilder;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.logging.Level;

public class PermissionMenu extends Menu {

    private Player player;
    private FPlayer fPlayer;

    private Permissable current;
    private int page;
    public PermissionMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getPermissionTitle(),
                6,
                MenuType.PERMISSION
        );

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.current = SpecialType.COLEADER.getPermissable();

        init();
        menuUpdate(this::init);

    }

    public void init() {

        this.executors.clear();

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        ItemStack fillItem = ItemLibrary.getInstance().create(ItemIcons.PERMISSION_FILL);

        for (SpecialType specialType : SpecialType.values()) {

            if (specialType == SpecialType.NEXT) {
                if (AtlasConfig.getInstance().getFaction().getMaxPermissionPage() > page) {
                    setItem(SpecialType.NEXT.getSlot(), SpecialType.NEXT.getItem().build(), event -> {
                        this.page++;
                        init();
                    });
                } else {
                    removeItem(SpecialType.NEXT.getSlot(), fillItem);
                }
                continue;
            } else if (specialType == SpecialType.PREVIOUS) {
                if (page > 0) {
                    setItem(SpecialType.PREVIOUS.getSlot(), SpecialType.PREVIOUS.getItem().build(), event -> {
                        this.page--;
                        init();
                    });
                } else {
                    removeItem(SpecialType.PREVIOUS.getSlot(), fillItem);
                }
                continue;
            }

            if (specialType.getPermissable() != null) {

                ItemBuilder permissableItem = specialType.getItem();

                if (specialType.getPermissable() == current) {
                    permissableItem.setGlowing(true);
                    setItem(specialType.getSlot(), permissableItem.build(), event -> {
                        current = specialType.getPermissable();
                        init();
                    });
                } else {
                    permissableItem.setGlowing(false);
                    setItem(specialType.getSlot(), permissableItem.build(), event -> {
                        current = specialType.getPermissable();
                        init();
                    });
                }
            }
        }

        int countSlot = 16 * page;

        for (Map.Entry<PermissableAction, Integer> permission : settings.getPermissionSlots().entrySet()) {
            PermissableAction action = permission.getKey();
            if (action == PermissableAction.DISGUISE) continue;

            int slot = permission.getValue();

            if (slot < countSlot || slot > countSlot + 15) continue;

            slot = convertSlot(slot - countSlot);

            if (fPlayer == null || current == null) {
                player.closeInventory();
                break;
            }

            int finalSlot = slot;

            Access access = fPlayer.getFaction().getAccess(current, action);

            setItem(slot, action.build(fPlayer, current), event -> {
                try {
                    updatePermission(action);
                    setItem(finalSlot + 9, access.build());
                } catch (RuntimeException failure) {
                    reportPermissionFailure("permission item", action, failure);
                }
                init();
            });

            setItem(slot + 9, access.build(), event -> {
                try {
                    updatePermission(action);
                    setItem(finalSlot, action.build(fPlayer, current));
                } catch (RuntimeException failure) {
                    reportPermissionFailure("access item", action, failure);
                }
                init();
            });
        }

        for (int i = 0; i < getRows() * 9; i++) {
            if (this.executors.containsKey(i)) continue;
            setItem(i, fillItem);
        }
    }

    private void updatePermission(PermissableAction action) {
        Faction faction = fPlayer.getFaction();
        Map<PermissableAction, Access> factionPermissions = faction.getPermissions().get(current);
        Access updatedAccess = factionPermissions.get(action).getOpposite();

        Records.getInstance().addRecord(
                faction,
                FactionAction.PERMISSION,
                new FactionPermissionAction(
                        fPlayer.getPlayer(),
                        SpecialType.getByPermissable(current),
                        action,
                        updatedAccess
                )
        );

        factionPermissions.put(action, updatedAccess);
        TL.COMMAND_PERM_SET.send(
                fPlayer,
                new Refactor("<permission>", action.getName()),
                new Refactor("<status>", updatedAccess.getName()),
                new Refactor("<relation>", current.name())
        );
    }

    private void reportPermissionFailure(String source, PermissableAction action,
                                         RuntimeException failure) {
        String playerId = player == null ? "unknown" : player.getUniqueId().toString();
        String factionId = fPlayer == null ? "unknown" : fPlayer.getFactionId();
        String target = current == null ? "unknown" : current.name();
        String permission = action == null ? "unknown" : action.name();

        FactionsPlugin.getInstance().getLogger().log(
                Level.WARNING,
                "Failed to update a faction permission from the " + source
                        + " [playerId=" + playerId
                        + ", factionId=" + factionId
                        + ", target=" + target
                        + ", permission=" + permission + "].",
                failure
        );
    }

    private int round(double d) { // 0.6
        int i = (int) d; // 0
        double result = d - (double) i; // 0.6
        if (result > 0.0 && result < 0.5) { // 0.6
            return d < 0 ? -(i + 1) : i + 1;
        } else {
            return d < 0 ? -i : i;
        }
    }

    private int convertSlot(int slot) {
        switch (slot) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
                slot += 2;
                break;
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
                slot += 14;
                break;
            case 12:
            case 13:
            case 14:
            case 15:
                slot += 27;
            default:
                break;
        }
        return slot;
    }

    public enum SpecialType implements ItemKey {

        COLEADER(0 * 9),
        MODERATOR(1 * 9),
        MEMBER(2 * 9),
        RECRUIT(3 * 9),
        ALLY(4 * 9),
        TRUCE(5 * 9),

        PREVIOUS(47),
        NEXT(52),
        ;

        private final int slot;
        private final String path;

        public int getSlot() {
            return slot;
        }

        SpecialType(int slot) {
            this.slot = slot;
            this.path = "perm-settings.special-items." + name().toLowerCase();
        }

        public ItemBuilder getItem() {
            return new ItemBuilder(ItemLibrary.getInstance().create(this));
        }

        @Override
        public String getPath() {
            return path;
        }

        public Permissable getPermissable() {
            switch(this) {
                case ALLY:
                    return Relation.ALLY;
                case COLEADER:
                    return Role.COLEADER;
                case MEMBER:
                    return Role.NORMAL;
                case MODERATOR:
                    return Role.MODERATOR;
                case RECRUIT:
                    return Role.RECRUIT;
                case TRUCE:
                    return Relation.TRUCE;
                default:
                    return null;
            }
        }

        public static SpecialType getByPermissable(Permissable perm) {
            if (perm instanceof Role) {
                Role role = (Role) perm;
                switch (role) {
                    case COLEADER:
                        return COLEADER;
                    case MODERATOR:
                        return MODERATOR;
                    case NORMAL:
                        return MEMBER;
                    case RECRUIT:
                        return RECRUIT;
                    default:
                        return null;
                }
            } else if (perm instanceof Relation) {
                Relation relation = (Relation) perm;
                switch (relation) {
                    case ALLY:
                        return ALLY;
                    case TRUCE:
                        return TRUCE;
                    default:
                        return null;
                }
            }
            return null;
        }

    }
}
