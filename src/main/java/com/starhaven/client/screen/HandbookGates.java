package com.starhaven.client.screen;

import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stage 7D: handbook chapters that stay hidden until the player knows one of the listed recipes
 * ({@code assets/starhaven/handbook_gates.json}: chapter id → recipe ids). Equipment chapters open once the player
 * has picked up the family's material (the vanilla recipe-unlock advancement teaches the recipes), so the guide never
 * spoils what a player has not found. Chapters without a gate are always shown.
 */
public final class HandbookGates {

    private static Map<String, List<ResourceLocation>> gates;

    private HandbookGates() {}

    private static Map<String, List<ResourceLocation>> gates() {
        if (gates != null) return gates;
        Map<String, List<ResourceLocation>> out = new HashMap<>();
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(com.starhaven.Starhaven.id("handbook_gates.json"));
            if (res.isPresent()) {
                try (var reader = res.get().openAsReader()) {
                    var json = JsonParser.parseReader(reader).getAsJsonObject();
                    for (var e : json.entrySet()) {
                        out.put(e.getKey(), e.getValue().getAsJsonArray().asList().stream()
                            .map(j -> ResourceLocation.parse(j.getAsString())).toList());
                    }
                }
            }
        } catch (Exception e) {
            com.starhaven.Starhaven.LOG.error("Could not read the handbook gates", e);
        }
        gates = out;
        return out;
    }

    /** Whether the chapter is shown to the local player. */
    public static boolean visible(String chapter) {
        List<ResourceLocation> needs = gates().get(chapter);
        if (needs == null || needs.isEmpty()) return true;
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        var book = player.getRecipeBook();
        for (ResourceLocation id : needs) if (book.contains(id)) return true;
        return false;
    }
}
