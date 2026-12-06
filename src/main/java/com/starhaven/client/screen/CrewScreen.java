package com.starhaven.client.screen;

import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiPanelScreen;
import com.starhaven.client.ui.UiTextField;
import com.starhaven.space.Panels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * Crew panel (Stage 5, redrawn in Stage 7), opened from the PDA. Without a crew: create one, or accept an invitation. In
 * a crew: the members (online / offline as icon + word, the founder starred), invite players who are online and
 * crewless, leave; the founder can rename and remove members. What a crew shares is shown as three icons with words.
 * Same panel data and actions as before.
 */
public class CrewScreen extends UiPanelScreen {

    private static final String K = "screen.starhaven.ui.crew.";
    private String typed;

    public CrewScreen(CompoundTag data) {
        super(Component.translatable("crew.starhaven.title"), Panels.CREW, data);
    }

    private boolean inCrew() {
        return data.contains("crew");
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean founder = data.getBoolean("founder");
        UiNode title = Parts.titleBar(this.title, inCrew() ? () -> Component.literal(data.getString("crew")) : null);
        UiTextField name = new UiTextField(ui, Component.translatable("crew.starhaven.name"),
            typed != null ? typed : inCrew() ? data.getString("crew") : "", 32).onChange(v -> typed = v);
        name.id("name");
        Flex nameRow = Flex.row(4, Text.of(Component.translatable("crew.starhaven.name")).tone(Tone.DIM).align(Flex.Align.CENTER), name.grow(1));
        Flex columns;
        if (inCrew()) {
            name.editable(founder);
            UiButton rename = new UiButton(() -> Component.translatable("crew.starhaven.rename"), () -> act("rename", name.value()))
                .kind(UiButton.Kind.LIGHT).enabledWhen(() -> founder).id("rename");
            rename.tooltip(() -> founder ? null : Component.translatable(K + "founder_only"));
            nameRow.add(rename);
            nameRow.add(new UiButton(() -> Component.translatable("crew.starhaven.leave"), () -> act("leave", "")).kind(UiButton.Kind.LIGHT)
                .icon("left").id("leave"));

            ScrollBox members = new ScrollBox(2);
            for (Tag t : data.getList("members", Tag.TAG_COMPOUND)) {
                CompoundTag m = (CompoundTag) t;
                boolean online = m.getBoolean("online");
                Flex row = Flex.row(4,
                    Icon.of(online ? "dot" : "minus", online ? UiColors.good() : 0xFF92A9B8)
                        .says(() -> Component.translatable(online ? K + "online" : K + "offline")).align(Flex.Align.CENTER),
                    Text.of(Component.literal(m.getString("name"))).grow(1).align(Flex.Align.CENTER),
                    Text.of(Component.translatable(m.getBoolean("founder") ? K + "founder" : online ? K + "online" : K + "offline"))
                        .tone(m.getBoolean("founder") ? Tone.ACCENT : online ? Tone.GOOD : Tone.DIM).align(Flex.Align.CENTER));
                if (founder && !m.getBoolean("founder")) {
                    String uuid = m.getString("uuid");
                    UiButton remove = new UiButton(() -> Component.translatable(K + "remove"), () -> act("remove", uuid))
                        .kind(UiButton.Kind.LIGHT).icon("cross").iconOnly().id("remove_" + uuid);
                    remove.tooltip(() -> Component.translatable("crew.starhaven.remove_tip"));
                    row.add(remove);
                }
                members.add(row);
            }
            members.id("members");
            ScrollBox invite = new ScrollBox(2);
            ListTag candidates = data.getList("candidates", Tag.TAG_COMPOUND);
            if (candidates.isEmpty()) invite.add(Text.of(Component.translatable("crew.starhaven.nobody_to_invite")).tone(Tone.DIM).wrap());
            for (Tag t : candidates) {
                CompoundTag m = (CompoundTag) t;
                String uuid = m.getString("uuid");
                boolean invited = m.getBoolean("invited");
                invite.add(Flex.row(4, Icon.of("person", UiColors.TEAL).align(Flex.Align.CENTER),
                    Text.of(Component.literal(m.getString("name"))).grow(1).align(Flex.Align.CENTER),
                    new UiButton(() -> Component.translatable(invited ? "crew.starhaven.invited" : "crew.starhaven.invite"), () -> act("invite", uuid))
                        .kind(UiButton.Kind.LIGHT).icon(invited ? "check" : "plus").enabledWhen(() -> !invited).id("invite_" + uuid)));
            }
            invite.id("candidates");
            columns = Flex.row(5,
                new Frame(Frame.Style.DISPLAY, Flex.col(3, Text.of(Component.translatable("crew.starhaven.members")).tone(Tone.ACCENT), members.grow(1))).grow(1),
                new Frame(Frame.Style.DISPLAY, Flex.col(3, Text.of(Component.translatable("crew.starhaven.invite_header")).tone(Tone.ACCENT), invite.grow(1))).grow(1));
        } else {
            name.hint(Component.translatable("crew.starhaven.name_hint"));
            nameRow.add(new UiButton(() -> Component.translatable("crew.starhaven.create"), () -> act("create", name.value())).icon("plus").id("create"));
            ScrollBox invites = new ScrollBox(2);
            ListTag list = data.getList("invites", Tag.TAG_COMPOUND);
            if (list.isEmpty()) invites.add(Text.of(Component.translatable("crew.starhaven.no_invitations")).tone(Tone.DIM).wrap());
            for (Tag t : list) {
                CompoundTag inv = (CompoundTag) t;
                String id = Integer.toString(inv.getInt("id"));
                invites.add(Flex.row(4,
                    Text.of(Component.translatable("crew.starhaven.invite_row", inv.getString("name"), inv.getString("from"))).wrap().grow(1)
                        .align(Flex.Align.CENTER),
                    new UiButton(() -> Component.translatable("crew.starhaven.accept"), () -> act("accept", id)).icon("check").id("accept_" + id),
                    new UiButton(() -> Component.translatable("crew.starhaven.decline"), () -> act("decline", id)).kind(UiButton.Kind.LIGHT)
                        .icon("cross").id("decline_" + id)));
            }
            invites.id("invites");
            columns = Flex.row(5, new Frame(Frame.Style.DISPLAY, Flex.col(3,
                Text.of(Component.translatable("crew.starhaven.invitations")).tone(Tone.ACCENT), invites.grow(1))).grow(1));
        }
        // what a crew shares: three icons with words, then the explanation
        FlowRow shares = new FlowRow(10,
            share("flask", K + "shares_research"), share("pin", K + "shares_pads"), share("ship", K + "shares_ships"));
        UiNode explain = new Frame(Frame.Style.INSET, Flex.col(3, shares,
            Text.of(Component.translatable("crew.starhaven.explain")).wrap().tone(Tone.DIM)));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, nameRow, columns.grow(1).min(0, 40), explain));
    }

    private static UiNode share(String icon, String key) {
        return Flex.row(3, Icon.of(icon, UiColors.TEAL_DK).align(Flex.Align.CENTER), Text.of(Component.translatable(key)).tone(Tone.NORMAL));
    }
}
