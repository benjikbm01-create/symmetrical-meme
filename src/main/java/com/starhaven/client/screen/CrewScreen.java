package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.space.Panels;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * Crew panel (Stage 5), opened from the PDA. Without a crew: create one, or accept an invitation. In a crew: the
 * members (online dot), invite players who are online and crewless, leave; the founder can rename and remove members.
 * What a crew shares is explained on the screen: research, crew landing pads and crew spacecraft.
 */
public class CrewScreen extends PanelScreen {

    private static final int W = 320, H = 210, ROW = 16, ROWS = 7;
    private EditBox name;
    private int scroll;

    public CrewScreen(CompoundTag data) {
        super(Component.translatable("crew.starhaven.title"), Panels.CREW, data, W, H);
    }

    private boolean inCrew() {
        return data.contains("crew");
    }

    @Override
    protected void init() {
        super.init();
        int y = top + 22;
        name = addRenderableWidget(new EditBox(font, left + 8, y, 180, 16, Component.translatable("crew.starhaven.name")));
        name.setMaxLength(32);
        if (inCrew()) {
            name.setValue(data.getString("crew"));
            name.setEditable(data.getBoolean("founder"));
            Button rename = addRenderableWidget(Button.builder(Component.translatable("crew.starhaven.rename"), b -> act("rename", name.getValue()))
                .bounds(left + 194, y, 58, 16).build());
            rename.active = data.getBoolean("founder");
            addRenderableWidget(Button.builder(Component.translatable("crew.starhaven.leave"), b -> act("leave", ""))
                .bounds(left + 256, y, 56, 16).build());
            // members (left) — the founder can remove others
            ListTag members = data.getList("members", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(ROWS, members.size()); i++) {
                CompoundTag m = members.getCompound(i);
                if (data.getBoolean("founder") && !m.getBoolean("founder")) {
                    String uuid = m.getString("uuid");
                    addRenderableWidget(Button.builder(Component.literal("✖"), b -> act("remove", uuid))
                        .bounds(left + 140, top + 58 + i * ROW, 14, 14)
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("crew.starhaven.remove_tip"))).build());
                }
            }
            // players online and without a crew (right): invite
            ListTag candidates = data.getList("candidates", Tag.TAG_COMPOUND);
            scroll = Math.max(0, Math.min(scroll, Math.max(0, candidates.size() - ROWS)));
            for (int i = 0; i < Math.min(ROWS, candidates.size() - scroll); i++) {
                CompoundTag m = candidates.getCompound(i + scroll);
                String uuid = m.getString("uuid");
                Button inv = addRenderableWidget(Button.builder(Component.translatable(m.getBoolean("invited") ? "crew.starhaven.invited" : "crew.starhaven.invite"),
                    b -> act("invite", uuid)).bounds(left + W - 70, top + 58 + i * ROW, 62, 14).build());
                inv.active = !m.getBoolean("invited");
            }
        } else {
            name.setHint(Component.translatable("crew.starhaven.name_hint"));
            addRenderableWidget(Button.builder(Component.translatable("crew.starhaven.create"), b -> act("create", name.getValue()))
                .bounds(left + 194, y, 118, 16).build());
            ListTag invites = data.getList("invites", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(ROWS, invites.size()); i++) {
                CompoundTag inv = invites.getCompound(i);
                String id = Integer.toString(inv.getInt("id"));
                addRenderableWidget(Button.builder(Component.translatable("crew.starhaven.accept"), b -> act("accept", id))
                    .bounds(left + W - 130, top + 58 + i * ROW, 58, 14).build());
                addRenderableWidget(Button.builder(Component.translatable("crew.starhaven.decline"), b -> act("decline", id))
                    .bounds(left + W - 68, top + 58 + i * ROW, 60, 14).build());
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int y = top + 44;
        if (inCrew()) {
            UiTheme.display(g, left + 6, y, 152, ROWS * ROW + 18);
            g.drawString(font, Component.translatable("crew.starhaven.members"), left + 10, y + 3, UiTheme.CYAN, false);
            ListTag members = data.getList("members", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(ROWS, members.size()); i++) {
                CompoundTag m = members.getCompound(i);
                int ry = top + 61 + i * ROW;
                g.fill(left + 11, ry + 2, left + 15, ry + 6, m.getBoolean("online") ? UiTheme.GO : 0xFF5C6B78);
                String n = m.getString("name") + (m.getBoolean("founder") ? " ★" : "");
                g.drawString(font, UiTheme.fit(font, n, 116), left + 19, ry, UiTheme.TEXT, false);
            }
            UiTheme.display(g, left + 162, y, W - 168, ROWS * ROW + 18);
            g.drawString(font, Component.translatable("crew.starhaven.invite_header"), left + 166, y + 3, UiTheme.CYAN, false);
            ListTag candidates = data.getList("candidates", Tag.TAG_COMPOUND);
            if (candidates.isEmpty()) {
                UiTheme.paragraph(g, font, Component.translatable("crew.starhaven.nobody_to_invite"), left + 166, y + 16, W - 176, UiTheme.TEXT_DIM);
            }
            for (int i = 0; i < Math.min(ROWS, candidates.size() - scroll); i++) {
                CompoundTag m = candidates.getCompound(i + scroll);
                g.drawString(font, UiTheme.fit(font, m.getString("name"), W - 250), left + 166, top + 61 + i * ROW, UiTheme.TEXT, false);
            }
        } else {
            UiTheme.display(g, left + 6, y, W - 12, ROWS * ROW + 18);
            g.drawString(font, Component.translatable("crew.starhaven.invitations"), left + 10, y + 3, UiTheme.CYAN, false);
            ListTag invites = data.getList("invites", Tag.TAG_COMPOUND);
            if (invites.isEmpty()) {
                UiTheme.paragraph(g, font, Component.translatable("crew.starhaven.no_invitations"), left + 10, y + 16, W - 24, UiTheme.TEXT_DIM);
            }
            for (int i = 0; i < Math.min(ROWS, invites.size()); i++) {
                CompoundTag inv = invites.getCompound(i);
                g.drawString(font, UiTheme.fit(font, Component.translatable("crew.starhaven.invite_row", inv.getString("name"), inv.getString("from")).getString(),
                    W - 150), left + 10, top + 61 + i * ROW, UiTheme.TEXT, false);
            }
        }
        UiTheme.paragraph(g, font, Component.translatable("crew.starhaven.explain"), left + 8, top + H - 34, W - 16, UiTheme.TEXT_DIM);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        rebuildWidgets();
        return true;
    }
}
