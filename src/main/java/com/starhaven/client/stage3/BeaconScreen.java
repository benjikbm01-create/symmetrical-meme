package com.starhaven.client.stage3;

import com.starhaven.client.UiTheme;
import com.starhaven.explore.SurveyBeaconBlockEntity;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Name a Survey Beacon and pick its lamp colour (shown on the compass and the PDA map). */
public class BeaconScreen extends Screen {

    private static final int W = 220, H = 110;
    private final BlockPos pos;
    private final String initialName;
    private int colour;
    private EditBox name;
    private int left, top;

    public BeaconScreen(BlockPos pos, String name, int colour) {
        super(Component.translatable("block.starhaven.survey_beacon"));
        this.pos = pos;
        this.initialName = name;
        this.colour = colour;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        name = addRenderableWidget(new EditBox(font, left + 10, top + 34, W - 20, 18, Component.translatable("beacon.starhaven.name")));
        name.setMaxLength(24);
        name.setValue(initialName);
        for (int i = 0; i < SurveyBeaconBlockEntity.COLOURS.length; i++) {
            int idx = i;
            addRenderableWidget(Button.builder(Component.literal(idx == colour ? "●" : " "), b -> { colour = idx; rebuildWidgets(); })
                .bounds(left + 10 + i * 25, top + 62, 22, 14).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(left + W - 70, top + H - 24, 60, 18).build());
        setInitialFocus(name);
    }

    @Override
    public void onClose() {
        ClientPlayNetworking.send(new ModNetwork.BeaconEdit(pos, name.getValue(), colour));
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, left, top, W, H);
        UiTheme.title(g, font, left, top, W, title);
        g.drawString(font, Component.translatable("beacon.starhaven.name"), left + 10, top + 23, UiTheme.TEXT_DARK, false);
        for (int i = 0; i < SurveyBeaconBlockEntity.COLOURS.length; i++) {
            g.fill(left + 12 + i * 25, top + 79, left + 30 + i * 25, top + 83, 0xFF000000 | SurveyBeaconBlockEntity.COLOURS[i]);
        }
        g.drawString(font, Component.translatable("beacon.starhaven.help"), left + 10, top + H - 19, UiTheme.TEXT_DARK, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
