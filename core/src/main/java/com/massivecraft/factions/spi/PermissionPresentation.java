package com.massivecraft.factions.spi;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

public final class PermissionPresentation {

    private static final Provider DEFAULT_PROVIDER = new UnavailableProvider();
    private static Provider provider = DEFAULT_PROVIDER;

    private PermissionPresentation() {}

    public static void install(Provider provider) {
        PermissionPresentation.provider = Objects.requireNonNull(provider, "provider");
    }

    public static void reset() {
        provider = DEFAULT_PROVIDER;
    }

    public static ItemStack build(Access access) {
        return provider.build(access);
    }

    public static ItemStack build(PermissableAction action, FPlayer fPlayer, Permissable permissable) {
        return provider.build(action, fPlayer, permissable);
    }

    public static String replace(
            PermissableAction action,
            String value,
            FPlayer fPlayer,
            Permissable permissable
    ) {
        return provider.replace(action, value, fPlayer, permissable);
    }

    public interface Provider {

        ItemStack build(Access access);

        ItemStack build(PermissableAction action, FPlayer fPlayer, Permissable permissable);

        String replace(PermissableAction action, String value, FPlayer fPlayer, Permissable permissable);
    }

    private static final class UnavailableProvider implements Provider {

        @Override
        public ItemStack build(Access access) {
            throw unavailable();
        }

        @Override
        public ItemStack build(PermissableAction action, FPlayer fPlayer, Permissable permissable) {
            throw unavailable();
        }

        @Override
        public String replace(
                PermissableAction action,
                String value,
                FPlayer fPlayer,
                Permissable permissable
        ) {
            throw unavailable();
        }

        private IllegalStateException unavailable() {
            return new IllegalStateException("Permission presentation is unavailable outside an active platform.");
        }
    }
}
