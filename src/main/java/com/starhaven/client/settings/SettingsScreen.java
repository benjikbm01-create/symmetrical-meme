package com.starhaven.client.settings;

import com.starhaven.client.audio.AudioLog;
import com.starhaven.client.audio.AudioSettings;
import com.starhaven.client.hud.HudElement;
import com.starhaven.client.sky.celestial.SkyQuality;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.client.ui.UiSlider;
import com.starhaven.config.StarhavenConfig;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The one Starhaven settings screen (Stage 7), from the PDA ("Settings") or Mod Menu. <b>Accessibility</b>: larger text,
 * high contrast, the colour-blind-safe palette, reduced motion and flashes, with a live preview. <b>HUD</b>: the HUD
 * editor, and each element's visibility and size. <b>Display</b>: sky detail. <b>Audio</b>: Starhaven's volumes and music
 * options (what the old audio screen held). <b>Server</b>, kept apart: this server's gameplay rules — read-only for
 * players, editable by operators (and the host of a single-player world) through a packet the server validates.
 * Client settings save when the screen closes.
 */
public class SettingsScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.settings.";

    public enum Tab { ACCESSIBILITY, HUD, DISPLAY, AUDIO, SERVER }

    private static Tab lastTab = Tab.ACCESSIBILITY;
    @Nullable private final Screen parent;
    private Tab tab;

    public SettingsScreen(@Nullable Screen parent) {
        this(parent, lastTab);
    }

    public SettingsScreen(@Nullable Screen parent, Tab tab) {
        super(Component.translatable(K + "title"));
        this.parent = parent;
        this.tab = tab;
    }

    public Tab tab() {
        return tab;
    }

    public void show(Tab t) {
        tab = t;
        lastTab = t;
        if (minecraft != null) rebuildWidgets();
    }

    @Override
    public void onClose() {
        ClientSettings.save();
        AudioSettings.save();
        AudioLog.log("settings saved");
        minecraft.setScreen(parent);
    }

    @Override
    protected UiNode build(Ui ui) {
        FlowRow tabs = new FlowRow(2);
        for (Tab t : Tab.values()) {
            String icon = switch (t) {
                case ACCESSIBILITY -> "eye";
                case HUD -> "move";
                case DISPLAY -> "star";
                case AUDIO -> "sound";
                case SERVER -> "lock";
            };
            tabs.add(new UiButton(() -> Component.translatable(K + "tab." + t.name().toLowerCase(Locale.ROOT)), () -> show(t))
                .kind(UiButton.Kind.TAB).icon(icon).selectedWhen(() -> tab == t).id("tab_" + t.name().toLowerCase(Locale.ROOT)));
        }
        UiNode title = Parts.titleBar(this.title, null,
            new UiButton(() -> Component.translatable("gui.done"), this::onClose).kind(UiButton.Kind.LIGHT).icon("check").id("done"));
        ScrollBox body = new ScrollBox(4);
        switch (tab) {
            case ACCESSIBILITY -> accessibility(ui, body);
            case HUD -> hud(ui, body);
            case DISPLAY -> display(ui, body);
            case AUDIO -> audio(ui, body);
            case SERVER -> server(ui, body);
        }
        body.id("body_" + tab.name());
        UiNode content = new Frame(tab == Tab.SERVER ? Frame.Style.INSET : Frame.Style.DISPLAY, body).grow(1);
        if (tab == Tab.ACCESSIBILITY && width >= 460) content = Flex.row(5, content, preview().width(170));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, tabs, content.grow(1)));
    }

    // ------------------------------------------------------------------ rows

    private static UiNode heading(String key) {
        return Text.of(Component.translatable(key)).tone(Tone.ACCENT);
    }

    private static UiNode desc(Component c) {
        return Text.of(c).wrap().tone(Tone.DIM);
    }

    /** "Label ............ [control] value" and its description under it. */
    private Flex row(Component label, UiNode control, @Nullable UiNode value, @Nullable Component description) {
        Flex top = Flex.row(6, Text.of(label).lines(2).grow(1).align(Flex.Align.CENTER), control.align(Flex.Align.CENTER));
        if (value != null) top.add(value.align(Flex.Align.CENTER));
        Flex col = Flex.col(1, top);
        if (description != null) col.add(desc(description));
        return col;
    }

    private UiButton toggle(String id, BooleanSupplier get, Consumer<Boolean> set) {
        return new UiButton(() -> Component.translatable(get.getAsBoolean() ? K + "on" : K + "off"), () -> {
            set.accept(!get.getAsBoolean());
            rebuildWidgets();
        }).kind(UiButton.Kind.LIGHT).icon(() -> get.getAsBoolean() ? "check" : "minus").id(id);
    }

    private static UiNode percent(java.util.function.DoubleSupplier v) {
        return Text.of(() -> Component.translatable(K + "percent", Math.round(v.getAsDouble() * 100))).reserve("100%").end();
    }

    // ------------------------------------------------------------------ accessibility

    private void accessibility(Ui ui, ScrollBox body) {
        body.add(heading(K + "access.heading"));
        FlowRow sizes = new FlowRow(2);
        for (int i = 0; i <= 2; i++) {
            int steps = i;
            sizes.add(new UiButton(() -> Component.translatable(K + "text_size." + steps), () -> {
                ClientSettings.setTextSteps(steps);
                ClientSettings.save();
                rebuildWidgets();
            }).kind(UiButton.Kind.TAB).selectedWhen(() -> ClientSettings.textSteps() == steps).id("text_" + i));
        }
        body.add(row(Component.translatable(K + "larger_text"), sizes, null, Component.translatable(K + "larger_text.desc",
            Math.round(uiScale * 100))));
        body.add(row(Component.translatable(K + "high_contrast"), toggle("contrast", ClientSettings::highContrast, ClientSettings::setHighContrast), null,
            Component.translatable(K + "high_contrast.desc")));
        body.add(row(Component.translatable(K + "colour_blind"), toggle("colour_blind", ClientSettings::colourBlind, ClientSettings::setColourBlind), null,
            Component.translatable(K + "colour_blind.desc")));
        body.add(row(Component.translatable(K + "reduced_motion"), toggle("motion", ClientSettings::reducedMotion, ClientSettings::setReducedMotion), null,
            Component.translatable(K + "reduced_motion.desc")));
        if (width < 460) body.add(preview());
        body.add(row(Component.translatable(K + "narrator"), new Spacer(0), null, Component.translatable(K + "narrator.desc")));
    }

    /** What the palette looks like now: chips, a gauge and a checklist. */
    private UiNode preview() {
        return new Frame(Frame.Style.DISPLAY, Flex.col(4,
            Text.of(Component.translatable(K + "preview")).tone(Tone.ACCENT),
            new FlowRow(3,
                new Chip(() -> Component.translatable(K + "sample.ok"), () -> "check", () -> Tone.GOOD),
                new Chip(() -> Component.translatable(K + "sample.low"), () -> "warning", () -> Tone.WARN),
                new Chip(() -> Component.translatable(K + "sample.off"), () -> "bolt", () -> Tone.BAD)),
            new Bar(() -> 0.6, UiColors::good).says(() -> Component.translatable(K + "sample.bar")),
            new Bar(() -> 0.25, UiColors::warn).says(() -> Component.translatable(K + "sample.bar")),
            Parts.check(() -> true, () -> Component.translatable(K + "sample.check_ok")),
            Parts.check(() -> false, () -> Component.translatable(K + "sample.check_missing")),
            Text.of(Component.translatable(K + "sample.text")).wrap()));
    }

    // ------------------------------------------------------------------ HUD

    private void hud(Ui ui, ScrollBox body) {
        boolean inWorld = minecraft.player != null;
        UiButton editor = new UiButton(() -> Component.translatable(K + "hud.editor"), () -> minecraft.setScreen(new HudEditorScreen(this)))
            .icon("move").enabledWhen(() -> inWorld).id("hud_editor");
        editor.tooltip(() -> inWorld ? Component.translatable(K + "hud.editor.desc") : Component.translatable(K + "hud.editor.no_world"));
        UiButton reset = new UiButton(() -> Component.translatable(K + "hud.reset"), () -> {
            ClientSettings.resetHud();
            ClientSettings.save();
            rebuildWidgets();
        }).kind(UiButton.Kind.LIGHT).icon("reset").id("hud_reset");
        body.add(Flex.row(5, desc(Component.translatable(K + "hud.desc")).grow(1).align(Flex.Align.CENTER), editor, reset));
        body.add(new Seam());
        for (HudElement e : HudElement.values()) {
            String id = e.id();
            UiSlider size = new UiSlider(Component.translatable(e.key()), 0.5, 2.0, 0.1, () -> ClientSettings.hud(id).scale(),
                v -> ClientSettings.setHud(id, ClientSettings.hud(id).withScale((float) v)), v -> Component.translatable(K + "percent", Math.round(v * 100)));
            size.id("size_" + id);
            Flex controls = Flex.row(4,
                toggle("show_" + id, () -> ClientSettings.hud(id).visible(), v -> ClientSettings.setHud(id, ClientSettings.hud(id).withVisible(v))),
                size.width(70), percent(() -> ClientSettings.hud(id).scale()));
            if (ClientSettings.hud(id).custom()) {
                controls.add(new UiButton(() -> Component.translatable(K + "hud.auto"), () -> {
                    ClientSettings.setHud(id, ClientSettings.hud(id).auto());
                    rebuildWidgets();
                }).kind(UiButton.Kind.LIGHT).icon("reset").iconOnly().id("auto_" + id));
            }
            body.add(row(Component.translatable(e.key()), controls, null, null));
        }
    }

    // ------------------------------------------------------------------ display

    private void display(Ui ui, ScrollBox body) {
        body.add(heading(K + "display.heading"));
        FlowRow q = new FlowRow(2);
        for (SkyQuality s : SkyQuality.values()) {
            q.add(new UiButton(() -> Component.translatable(K + "sky." + s.name().toLowerCase(Locale.ROOT)), () -> {
                SkyQuality.set(s);
                rebuildWidgets();
            }).kind(UiButton.Kind.TAB).selectedWhen(() -> SkyQuality.get() == s).id("sky_" + s.name().toLowerCase(Locale.ROOT)));
        }
        body.add(row(Component.translatable(K + "sky"), q, null, Component.translatable(K + "sky.desc")));
        body.add(row(Component.translatable(K + "shaders"), new Spacer(0), null, Component.translatable(K + "shaders.desc")));
    }

    // ------------------------------------------------------------------ audio (what the old audio screen held)

    private void audio(Ui ui, ScrollBox body) {
        body.add(heading(K + "audio.heading"));
        body.add(desc(Component.translatable("audio.starhaven.help")));
        String[] keys = {"music", "suit", "ambience", "machinery", "vehicles", "creatures", "warnings"};
        AudioSettings.Group[] groups = {AudioSettings.Group.MUSIC, AudioSettings.Group.SUIT, AudioSettings.Group.AMBIENCE,
            AudioSettings.Group.MACHINERY, AudioSettings.Group.VEHICLES, AudioSettings.Group.CREATURES, AudioSettings.Group.WARNINGS};
        for (int i = 0; i < keys.length; i++) {
            AudioSettings.Group gr = groups[i];
            UiSlider s = new UiSlider(Component.translatable("audio.starhaven." + keys[i]), 0, 1, 0.05, () -> AudioSettings.volume(gr),
                v -> AudioSettings.setVolume(gr, (float) v), v -> Component.translatable(K + "percent", Math.round(v * 100)));
            s.id("vol_" + keys[i]);
            body.add(row(Component.translatable("audio.starhaven." + keys[i]), s.width(110), percent(() -> AudioSettings.volume(gr)),
                Component.translatable("audio.starhaven." + keys[i] + ".desc")));
        }
        UiSlider vac = new UiSlider(Component.translatable("audio.starhaven.vacuum_filter"), 0, 1, 0.05, AudioSettings::vacuumFilter,
            v -> AudioSettings.setVacuumFilter((float) v), v -> Component.translatable(K + "percent", Math.round(v * 100)));
        vac.id("vacuum_filter");
        body.add(row(Component.translatable("audio.starhaven.vacuum_filter"), vac.width(110), percent(AudioSettings::vacuumFilter),
            Component.translatable("audio.starhaven.vacuum_filter.desc")));
        body.add(new Seam());
        body.add(row(Component.translatable("audio.starhaven.director"), toggle("director", AudioSettings::musicDirector, AudioSettings::setMusicDirector), null,
            Component.translatable("audio.starhaven.director.desc")));
        body.add(row(Component.translatable("audio.starhaven.earth_music"), toggle("earth_music", AudioSettings::earthMusic, AudioSettings::setEarthMusic),
            null, Component.translatable("audio.starhaven.earth_music.desc")));
        body.add(row(Component.translatable("audio.starhaven.silence_gaps"), toggle("silence_gaps", AudioSettings::silenceGaps, AudioSettings::setSilenceGaps),
            null, Component.translatable("audio.starhaven.silence_gaps.desc")));
    }

    // ------------------------------------------------------------------ server rules (read-only unless operator)

    private boolean canEditServer() {
        if (minecraft.player == null) return false;
        return minecraft.player.hasPermissions(2) || minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null
            && minecraft.getSingleplayerServer().isSingleplayerOwner(minecraft.player.getGameProfile());
    }

    private void server(Ui ui, ScrollBox body) {
        if (minecraft.player == null) {
            body.add(Flex.row(4, Icon.of("info", UiColors.TEAL_DK).align(Flex.Align.START), desc(Component.translatable(K + "server.no_world")).grow(1)));
            return;
        }
        boolean op = canEditServer();
        body.add(Flex.row(4, Icon.of(op ? "gear" : "lock", op ? UiColors.TEAL_DK : 0xFF4A5863).align(Flex.Align.START),
            Text.of(Component.translatable(op ? K + "server.operator" : K + "server.read_only")).wrap().tone(op ? Tone.ACCENT : Tone.NORMAL).grow(1)));
        body.add(new Seam());
        java.util.List<String> keys = new java.util.ArrayList<>(StarhavenConfig.keys());
        keys.sort(java.util.Comparator.comparing(k -> StarhavenConfig.EDITABLE.containsKey(k) ? 0 : 1));   // the ones you can change first
        for (String key : keys) {
            if (key.startsWith("client.")) continue;   // the Overworld sky switch is per world, not a gameplay rule
            StarhavenConfig.Range r = StarhavenConfig.EDITABLE.get(key);
            Component label = Component.translatable("config.starhaven." + key);
            Component desc = Component.translatable("config.starhaven." + key + ".desc", StarhavenConfig.defaultValue(key));
            UiNode value = Text.of(() -> Component.literal(String.format("%,d", StarhavenConfig.value(key)))).reserve("99,999").end();
            if (r != null && op) {
                UiButton minus = new UiButton(() -> Component.translatable(K + "less"), () -> send(key, StarhavenConfig.value(key) - r.step()))
                    .kind(UiButton.Kind.LIGHT).icon("minus").iconOnly().id("minus_" + key);
                UiButton plus = new UiButton(() -> Component.translatable(K + "more"), () -> send(key, StarhavenConfig.value(key) + r.step()))
                    .kind(UiButton.Kind.LIGHT).icon("plus").iconOnly().id("plus_" + key);
                UiButton reset = new UiButton(() -> Component.translatable(K + "default"), () -> send(key, StarhavenConfig.defaultValue(key)))
                    .kind(UiButton.Kind.LIGHT).icon("reset").iconOnly().id("default_" + key);
                body.add(row(label, Flex.row(2, minus, plus, reset), value, desc));
            } else {
                Icon lock = Icon.of(r != null ? "lock" : "info", 0xFF4A5863).says(() -> Component.translatable(r != null ? K + "server.op_only" : K + "server.file_only"));
                body.add(row(label, lock, value, desc));
            }
        }
    }

    private void send(String key, int value) {
        if (ClientPlayNetworking.canSend(ModNetwork.ServerSetting.TYPE)) ClientPlayNetworking.send(new ModNetwork.ServerSetting(key, value));
    }
}
