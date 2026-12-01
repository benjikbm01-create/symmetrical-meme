package com.starhaven.data;

import com.starhaven.Starhaven;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * World-wide record of which Starhaven versions have opened this world (in the overworld's data folder). Used to warn
 * loudly when a world saved by a newer Starhaven is opened by an older one (downgrades are not supported: restore the
 * backup taken before the update instead) and to keep a short history for support.
 */
public final class WorldInfo extends SavedData {

    private static final String NAME = "starhaven_world";
    private static final int HISTORY = 20;

    private int dataVersion = DataVersions.LEGACY;
    private final ListTag history = new ListTag();
    private boolean fresh = true;

    public static WorldInfo get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(WorldInfo::new, WorldInfo::load, null), NAME);
    }

    public int dataVersion() {
        return dataVersion;
    }

    /** Called once when the server starts. */
    public static void onServerStarted(MinecraftServer server) {
        WorldInfo info = get(server);
        String modVersion = FabricLoader.getInstance().getModContainer(Starhaven.MOD_ID)
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
        if (info.dataVersion > DataVersions.CURRENT) {
            Starhaven.LOG.error("**********************************************************************************");
            Starhaven.LOG.error("This world was saved by a NEWER Starhaven (data version {}), this is {} (data version {}).",
                info.dataVersion, modVersion, DataVersions.CURRENT);
            Starhaven.LOG.error("Downgrading is not supported and may lose data. Stop the server and restore the backup");
            Starhaven.LOG.error("you made before updating (see docs/SERVER_GUIDE.md, 'Rollback').");
            Starhaven.LOG.error("**********************************************************************************");
            return; // never lower the recorded version
        }
        if (info.fresh && info.dataVersion == DataVersions.LEGACY) {
            Starhaven.LOG.info("[data] world now records Starhaven {} (data version {}); any older Starhaven data upgrades once as it loads",
                modVersion, DataVersions.CURRENT);
        }
        String entry = modVersion + " (data " + DataVersions.CURRENT + ")";
        if (info.history.isEmpty() || !info.history.getString(info.history.size() - 1).equals(entry)) {
            info.history.add(StringTag.valueOf(entry));
            while (info.history.size() > HISTORY) info.history.remove(0);
        }
        info.dataVersion = DataVersions.CURRENT;
        info.fresh = false;
        info.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(DataVersions.KEY, dataVersion);
        tag.put("History", history.copy());
        return tag;
    }

    private static WorldInfo load(CompoundTag tag, HolderLookup.Provider registries) {
        WorldInfo info = new WorldInfo();
        info.dataVersion = DataVersions.read(tag);
        info.history.addAll(tag.getList("History", 8));
        info.fresh = false;
        return info;
    }
}
