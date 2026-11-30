package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * The Fabricator: categories on the left, blueprints in the middle, details on the right with every ingredient shown
 * as have/need. Crafting takes the materials straight from your inventory.
 */
public class FabricatorScreen extends Screen {

    private static final int W = 360;
    private static final int H = 220;
    private static final int ROW = 20;
    private static FabricatorRecipe.Category lastCategory = FabricatorRecipe.Category.TOOLS;

    private final BlockPos pos;
    private FabricatorRecipe.Category category = lastCategory;
    private FabricatorRecipe selected;
    private int left, top;
    private int scroll;
    private static final int VISIBLE = 8;
    private Button craft;

    public FabricatorScreen(BlockPos pos) {
        super(Component.translatable("block.starhaven.fabricator"));
        this.pos = pos;
    }

    private List<FabricatorRecipe> recipes() {
        return FabricatorRecipes.all().stream().filter(r -> r.category() == category).toList();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        if (selected == null || selected.category() != category) selected = recipes().isEmpty() ? null : recipes().getFirst();
        craft = addRenderableWidget(Button.builder(Component.translatable("fabricator.starhaven.craft"), b -> {
            if (selected != null) ClientPlayNetworking.send(new ModNetwork.Fabricate(pos, selected.id()));
        }).bounds(left + W - 106, top + H - 26, 98, 18).build());
    }

    private boolean unlocked(FabricatorRecipe r) {
        return r.unlocked(minecraft.player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries());
    }

    @Override
    public void tick() {
        craft.active = selected != null && unlocked(selected) && selected.affordable(minecraft.player);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, left, top, W, H);
        UiTheme.title(g, font, left, top, W, title);
        // Categories
        FabricatorRecipe.Category[] cats = FabricatorRecipe.Category.values();
        for (int i = 0; i < cats.length; i++) {
            int y = top + 22 + i * 28;
            boolean on = cats[i] == category;
            UiTheme.display(g, left + 6, y, 26, 26);
            if (on) g.fill(left + 7, y + 1, left + 31, y + 25, UiTheme.SELECTION);
            g.renderItem(icon(cats[i]), left + 11, y + 5);
        }
        // Blueprint list
        int lx = left + 38, ly = top + 22, lw = 130;
        UiTheme.display(g, lx, ly, lw, H - 30);
        g.drawString(font, category.title(), lx + 4, ly + 4, UiTheme.CYAN, false);
        List<FabricatorRecipe> list = recipes();
        scroll = Math.max(0, Math.min(scroll, list.size() - VISIBLE));
        for (int i = scroll; i < Math.min(list.size(), scroll + VISIBLE); i++) {
            FabricatorRecipe r = list.get(i);
            int y = ly + 16 + (i - scroll) * ROW;
            if (r == selected) g.fill(lx + 1, y - 1, lx + lw - 1, y + ROW - 1, UiTheme.SELECTION);
            g.renderItem(new ItemStack(r.result()), lx + 4, y + 1);
            boolean ok = unlocked(r);
            int color = !ok ? 0xFF5C6B78 : r.affordable(minecraft.player) ? UiTheme.TEXT : UiTheme.TEXT_DIM;
            String name = UiTheme.fit(font, r.result().getDescription().getString(), lw - 30);
            g.drawString(font, name, lx + 24, y + 5, color, false);
        }
        if (scroll > 0) g.drawString(font, "▲", lx + lw - 10, ly + 4, UiTheme.CYAN, false);
        if (scroll + VISIBLE < list.size()) g.drawString(font, "▼", lx + lw - 10, ly + H - 40, UiTheme.CYAN, false);
        // Details
        int dx = lx + lw + 6, dy = ly, dw = left + W - 6 - dx;
        UiTheme.display(g, dx, dy, dw, H - 58);
        if (selected == null) return;
        g.pose().pushPose();
        g.pose().translate(dx + 6, dy + 6, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(new ItemStack(selected.result()), 0, 0);
        g.pose().popPose();
        Component name = selected.count() > 1
            ? Component.literal(selected.count() + "× ").append(selected.result().getDescription()) : selected.result().getDescription();
        g.drawString(font, name, dx + 34, dy + 9, UiTheme.CYAN, false);
        int ty = UiTheme.paragraph(g, font, selected.description(), dx + 6, dy + 32, dw - 12, UiTheme.TEXT) + 4;
        if (!unlocked(selected)) {
            String need = selected.requiresDiscovery();
            Component lock = Discoveries.byId(need).isPresent()
                ? Component.translatable("fabricator.starhaven.requires_scan", Discoveries.byId(need).get().title())
                : Component.translatable("fabricator.starhaven.requires_research", Component.translatable("research.starhaven." + need));
            UiTheme.paragraph(g, font, lock, dx + 6, ty, dw - 12, UiTheme.ORANGE);
            return;
        }
        g.drawString(font, Component.translatable("fabricator.starhaven.needs"), dx + 6, ty, UiTheme.TEXT_DIM, false);
        ty += 11;
        for (FabricatorRecipe.Part part : selected.parts()) {
            int have = part.have(minecraft.player);
            boolean ok = minecraft.player.getAbilities().instabuild || have >= part.count();
            ItemStack icon = part.item() != null ? new ItemStack(part.item()) : new ItemStack(Items.WHITE_WOOL);
            g.renderItem(icon, dx + 6, ty - 3);
            g.drawString(font, UiTheme.fit(font, part.name().getString(), dw - 70), dx + 26, ty + 1, UiTheme.TEXT, false);
            String count = Math.min(have, 999) + " / " + part.count();
            g.drawString(font, count, dx + dw - 6 - font.width(count), ty + 1, ok ? UiTheme.GO : UiTheme.NO_GO, false);
            ty += 17;
        }
        if (!selected.affordable(minecraft.player)) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("fabricator.starhaven.missing_parts").getString(), W - 106 - 174 - 4), left + 174, top + H - 21, UiTheme.ORANGE, false);
        }
    }

    private static ItemStack icon(FabricatorRecipe.Category c) {
        return new ItemStack(switch (c) {
            case TOOLS -> ModItems.SCANNER;
            case EQUIPMENT -> ModItems.SPACESUIT_HELMET;
            case ELECTRONICS -> ModItems.SOLAR_PANEL;
            case HABITAT -> ModItems.STRUCTURAL_PANEL;
            case SURVIVAL -> ModItems.EMERGENCY_BEACON;
            case SPACECRAFT -> ModItems.SKYLARK_KIT;
            case VEHICLES -> ModItems.PATHFINDER_ROVER_KIT;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        FabricatorRecipe.Category[] cats = FabricatorRecipe.Category.values();
        for (int i = 0; i < cats.length; i++) {
            int y = top + 22 + i * 28;
            if (mouseX >= left + 6 && mouseX < left + 32 && mouseY >= y && mouseY < y + 26) g.renderTooltip(font, cats[i].title(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        FabricatorRecipe.Category[] cats = FabricatorRecipe.Category.values();
        for (int i = 0; i < cats.length; i++) {
            int y = top + 22 + i * 28;
            if (mx >= left + 6 && mx < left + 32 && my >= y && my < y + 26) {
                category = cats[i];
                lastCategory = category;
                scroll = 0;
                selected = recipes().isEmpty() ? null : recipes().getFirst();
                return true;
            }
        }
        List<FabricatorRecipe> list = recipes();
        int lx = left + 38, ly = top + 22;
        for (int i = scroll; i < Math.min(list.size(), scroll + VISIBLE); i++) {
            int y = ly + 16 + (i - scroll) * ROW;
            if (mx >= lx && mx < lx + 130 && my >= y - 1 && my < y + ROW - 1) {
                selected = list.get(i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(sy), Math.max(0, recipes().size() - VISIBLE)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
