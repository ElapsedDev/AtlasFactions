package com.massivecraft.factions.gateway;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.With;

/** Persistent consent for a single redeemed player link, separate from the live web session. */
@Getter
@RequiredArgsConstructor
public final class PortalApproval {

    private final String binding;
    @With private final boolean publicProfile;
    @With private final boolean publicFaction;
    @With private final boolean chat;
    private final boolean description;
    private final boolean open;
    private final boolean permissions;
    @With private final boolean serverChat;

    public PortalApproval(String binding, boolean publicProfile, boolean publicFaction, boolean chat,
                          boolean description, boolean open, boolean permissions) {
        this(binding, publicProfile, publicFaction, chat, description, open, permissions, false);
    }

    static PortalApproval empty(String binding) {
        return new PortalApproval(binding, false, false, false, false, false, false);
    }

    public boolean hasControl() {
        return description || open || permissions;
    }

    public boolean isEmpty() {
        return !publicProfile && !publicFaction && !chat && !serverChat && !hasControl();
    }

    public PortalApproval withoutLeadership() {
        return withPublicFaction(false).withControls(false, false, false);
    }

    PortalApproval withControls(boolean description, boolean open, boolean permissions) {
        if (this.description == description && this.open == open && this.permissions == permissions) return this;
        return new PortalApproval(binding, publicProfile, publicFaction, chat, description, open, permissions, serverChat);
    }

    boolean permits(String type) {
        switch (type) {
            case "description": return description;
            case "open": return open;
            case "permission": return permissions;
            default: return false;
        }
    }
}
