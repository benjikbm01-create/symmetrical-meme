package com.starhaven.client.infra;

import com.starhaven.client.odyssey.OdysseyScreen;
import com.starhaven.infra.InfraPanels;
import net.minecraft.nbt.CompoundTag;

/**
 * Stage 6I: the Fusion Reactor, Hub Console and Project Console screens. The Odyssey's server-driven layout under the
 * {@link InfraPanels#KIND} panel kind; while open it asks the server for fresh figures once a second (output, fuel,
 * service, the run), so the numbers move without pressing anything.
 */
public class InfraScreen extends OdysseyScreen {

    @Override
    protected String pageIcon() {
        String page = data.getString("page");
        return page.contains("fusion") ? "bolt" : page.contains("hub") ? "ship" : page.contains("project") ? "flask" : "gear";
    }

    private int clock;

    public InfraScreen(CompoundTag data) {
        super(InfraPanels.KIND, data);
    }

    @Override
    public void tick() {
        super.tick();
        // not while someone types in the text box (a refresh rebuilds the widgets and would take the focus away)
        if (++clock % 20 == 0 && !(getFocused() instanceof com.starhaven.client.ui.UiTextField)) act("refresh", "");
    }
}
