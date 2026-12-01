package com.starhaven.odyssey;

import net.minecraft.network.chat.Component;

/**
 * Who someone is aboard an Odyssey (simple ranks, no factions). Saved by name in the {@link com.starhaven.space.VesselRecord};
 * append new roles only. Anyone without a role is a visitor: they may board only while boarding is public, and then
 * count as a guest.
 */
public enum Role {
    GUEST, CREW, PILOT, CAPTAIN, OWNER;

    /** Start journeys from the bridge. */
    public boolean canFly() {
        return this == PILOT || this == CAPTAIN || this == OWNER;
    }

    /** Build and break ordinary blocks inside the ship, land shuttles in the bays, switch bay service. */
    public boolean canModify() {
        return ordinal() >= CREW.ordinal();
    }

    /** Invite, promote and remove people, change boarding and the reactor. */
    public boolean canManage() {
        return this == CAPTAIN || this == OWNER;
    }

    public String id() {
        return name().toLowerCase();
    }

    public Component displayName() {
        return Component.translatable("odyssey.starhaven.role." + id());
    }

    public static Role byId(String id) {
        for (Role r : values()) if (r.name().equalsIgnoreCase(id)) return r;
        return null;
    }
}
