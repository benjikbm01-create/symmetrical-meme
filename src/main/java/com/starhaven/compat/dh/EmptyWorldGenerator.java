package com.starhaven.compat.dh;

import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiDistantGeneratorMode;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiWorldGeneratorReturnType;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBiomeWrapper;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper;
import com.seibel.distanthorizons.api.interfaces.override.worldGenerator.AbstractDhApiChunkWorldGenerator;
import com.seibel.distanthorizons.api.objects.data.DhApiChunk;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;

import java.util.List;

/** Distant Horizons generator for void dimensions: every column is open, sunlit air (no terrain, no water). */
final class EmptyWorldGenerator extends AbstractDhApiChunkWorldGenerator {

    private final int minY, maxY;
    private final List<DhApiTerrainDataPoint> column;

    EmptyWorldGenerator(int minY, int maxY, IDhApiBlockStateWrapper air, IDhApiBiomeWrapper biome) {
        this.minY = minY;
        this.maxY = maxY;
        this.column = biome == null ? List.of() : List.of(DhApiTerrainDataPoint.create((byte) 0, 0, 15, minY, maxY, air, biome));
    }

    @Override
    public EDhApiWorldGeneratorReturnType getReturnType() {
        return EDhApiWorldGeneratorReturnType.API_CHUNKS;
    }

    @Override
    public DhApiChunk generateApiChunk(int chunkX, int chunkZ, EDhApiDistantGeneratorMode mode) {
        DhApiChunk chunk = DhApiChunk.create(chunkX, chunkZ, minY, maxY);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.setDataPoints(x, z, column);
        return chunk;
    }

    @Override
    public Object[] generateChunk(int chunkX, int chunkZ, EDhApiDistantGeneratorMode mode) {
        throw new UnsupportedOperationException("API chunks only");
    }

    @Override
    public void preGeneratorTaskStart() {}

    @Override
    public void close() {}
}
