package com.starhaven.client.screen;

import net.minecraft.nbt.CompoundTag;

/**
 * A screen fed by the server's panel data (navigation, docking port, shipyard…): the client hands new data to the open
 * screen of the same kind instead of opening another one. {@link PanelScreen} and the Stage 7 screens implement it.
 */
public interface PanelView {

    String kind();

    /** New data from the server for the open screen. */
    void update(CompoundTag data);

    /** The server's reference for this screen (which ship, block or page it shows). */
    CompoundTag ref();
}
