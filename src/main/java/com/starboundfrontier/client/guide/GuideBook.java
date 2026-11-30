package com.starboundfrontier.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.starboundfrontier.StarboundFrontier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Data-driven contents of the Frontier Field Guide (client side only).
 *
 * <h2>Files</h2>
 * <ul>
 *   <li>{@code assets/starbound_frontier/guide/chapters.json} &mdash; the reading order:
 *   {@code {"chapters": ["getting_started", "fuel_and_range", ...]}} (a bare JSON array also works). Every resource pack
 *   that ships this file <em>appends</em> its ids in pack order, skipping duplicates, so addons and later stages only add
 *   a file; {@code "replace": true} discards the order collected from lower packs first.</li>
 *   <li>{@code assets/<namespace>/guide/chapters/<path>.json} for each listed id ({@code "path"} means
 *   {@code starbound_frontier:path}): {@code {"title": "...", "icon": "<item id>", "pages": ["...", ...]}}.
 *   A page may also be an array of strings, joined with line breaks.</li>
 * </ul>
 *
 * <h2>Inline markup (per line of a page; {@code \n} starts a new line)</h2>
 * <ul>
 *   <li>{@code # Heading} &mdash; cyan sub-heading</li>
 *   <li>{@code - item} &mdash; bullet with a hanging indent</li>
 *   <li>{@code ! note} &mdash; amber caution line</li>
 *   <li>an empty line &mdash; vertical space</li>
 * </ul>
 *
 * Loaded lazily the first time the guide opens and cached; the cache is dropped on every client resource reload
 * ({@link GuideClient} registers the listener), so editing a resource pack and pressing F3+T updates the guide.
 * Malformed or missing chapters are logged and skipped, never fatal.
 */
public final class GuideBook {

    public static final ResourceLocation INDEX = StarboundFrontier.id("guide/chapters.json");
    private static final String CHAPTER_DIR = "guide/chapters/";

    @Nullable private static volatile List<GuideChapter> cache;

    private GuideBook() {}

    /** All chapters in reading order (possibly empty). Loads on first use after start-up or a resource reload. */
    public static List<GuideChapter> chapters() {
        List<GuideChapter> chapters = cache;
        if (chapters == null) {
            chapters = load(Minecraft.getInstance().getResourceManager());
            cache = chapters;
        }
        return chapters;
    }

    /** Drops the cache; the next {@link #chapters()} call re-reads the resource packs. */
    public static void invalidate() {
        cache = null;
    }

    static List<GuideChapter> load(ResourceManager resources) {
        List<GuideChapter> chapters = new ArrayList<>();
        for (ResourceLocation id : readIndex(resources)) {
            readChapter(resources, id).ifPresent(chapters::add);
        }
        StarboundFrontier.LOG.debug("Loaded {} field guide chapters", chapters.size());
        return List.copyOf(chapters);
    }

    private static Set<ResourceLocation> readIndex(ResourceManager resources) {
        Set<ResourceLocation> order = new LinkedHashSet<>();
        for (Resource resource : resources.getResourceStack(INDEX)) {
            try (Reader reader = resource.openAsReader()) {
                JsonElement root = JsonParser.parseReader(reader);
                JsonArray list;
                if (root.isJsonArray()) {
                    list = root.getAsJsonArray();
                } else if (root.isJsonObject()) {
                    JsonObject object = root.getAsJsonObject();
                    if (object.has("replace") && object.get("replace").getAsBoolean()) order.clear();
                    list = object.has("chapters") ? object.getAsJsonArray("chapters") : new JsonArray();
                } else {
                    throw new JsonParseException("expected an array or an object with \"chapters\"");
                }
                for (JsonElement entry : list) {
                    ResourceLocation id = chapterId(entry.getAsString());
                    if (id == null) StarboundFrontier.LOG.warn("Field guide: invalid chapter id '{}' in {}", entry, resource.sourcePackId());
                    else order.add(id);
                }
            } catch (IOException | RuntimeException e) {
                StarboundFrontier.LOG.error("Field guide: cannot read {} from {}: {}", INDEX, resource.sourcePackId(), e.toString());
            }
        }
        return order;
    }

    @Nullable
    private static ResourceLocation chapterId(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return raw.indexOf(':') >= 0 ? ResourceLocation.tryParse(raw) : ResourceLocation.tryBuild(StarboundFrontier.MOD_ID, raw);
    }

    private static Optional<GuideChapter> readChapter(ResourceManager resources, ResourceLocation id) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), CHAPTER_DIR + id.getPath() + ".json");
        Optional<Resource> resource = resources.getResource(file);
        if (resource.isEmpty()) {
            StarboundFrontier.LOG.warn("Field guide: chapter {} is listed but {} does not exist", id, file);
            return Optional.empty();
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String title = json.has("title") ? json.get("title").getAsString() : id.getPath();
            String icon = json.has("icon") ? json.get("icon").getAsString() : null;
            List<String> pages = new ArrayList<>();
            if (json.has("pages")) {
                for (JsonElement page : json.getAsJsonArray("pages")) pages.add(pageText(page));
            }
            if (pages.isEmpty()) StarboundFrontier.LOG.warn("Field guide: chapter {} has no pages", id);
            return Optional.of(new GuideChapter(id, title, GuideChapter.iconFor(icon), pages));
        } catch (IOException | RuntimeException e) {
            StarboundFrontier.LOG.error("Field guide: cannot read chapter {}: {}", file, e.toString());
            return Optional.empty();
        }
    }

    private static String pageText(JsonElement page) {
        if (page.isJsonArray()) {
            List<String> lines = new ArrayList<>();
            for (JsonElement line : page.getAsJsonArray()) lines.add(line.getAsString());
            return String.join("\n", lines);
        }
        return page.getAsString();
    }
}
