package com.starhaven.client.ui;

import com.starhaven.client.screen.PanelView;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Base of the Stage 7 server-driven consoles (docking port, shipyard, engineering, crew, the Odyssey and 6I panels):
 * the latest data the server sent, button presses sent back as the same {@code PanelAction}s as before (the server
 * checks every one again), and a rebuild of the layout whenever new data arrives (focus and scroll positions survive by
 * node id).
 */
public abstract class UiPanelScreen extends UiScreen implements PanelView {

    protected final String kind;
    protected CompoundTag data;

    protected UiPanelScreen(Component title, String kind, CompoundTag data) {
        super(title);
        this.kind = kind;
        this.data = data;
    }

    @Override
    public String kind() {
        return kind;
    }

    @Override
    public CompoundTag ref() {
        return data.getCompound("ref");
    }

    @Override
    public void update(CompoundTag data) {
        this.data = data;
        if (minecraft != null) rebuildWidgets();
    }

    public CompoundTag data() {
        return data;
    }

    protected void act(String action, String arg) {
        ClientPlayNetworking.send(new ModNetwork.PanelAction(kind, data.getCompound("ref"), action, arg));
    }

    /** A text component the server sent as JSON. */
    public static Component text(String json) {
        if (json == null || json.isEmpty()) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(json, Minecraft.getInstance().level.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }
}
