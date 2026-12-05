package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.compress.Compression;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cada bloque comprimido tiene sus recursos (los genera tools/compressed_blocks.py con la misma lista que Compression). */
class CompressedResourcesTest {
    private static JsonObject json(String path) throws Exception {
        try (InputStream in = CompressedResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "falta " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void everyBlockHasModelsLootRecipesAndNames() throws Exception {
        JsonObject es = json("/assets/caricraft/lang/es_es.json");
        JsonObject en = json("/assets/caricraft/lang/en_us.json");
        Set<String> tagged = new HashSet<>();
        json("/data/caricraft/tags/item/compressed_blocks.json").getAsJsonArray("values").forEach(v -> tagged.add(v.getAsString()));
        for (String base : Compression.BASES) {
            for (int tier = 1; tier <= Compression.TIERS; tier++) {
                String id = Compression.id(base, tier);
                String full = "caricraft:" + id;
                json("/assets/caricraft/blockstates/" + id + ".json");
                json("/assets/caricraft/models/block/" + id + ".json");
                json("/assets/caricraft/models/item/" + id + ".json");
                assertEquals(full, json("/data/caricraft/loot_table/blocks/" + id + ".json").getAsJsonArray("pools").get(0)
                        .getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
                String previous = tier == 1 ? "minecraft:" + base : "caricraft:" + Compression.id(base, tier - 1);
                JsonObject pack = json("/data/caricraft/recipe/compressed/" + base + "_" + tier + ".json");
                assertEquals(previous, pack.getAsJsonObject("key").getAsJsonObject("#").get("item").getAsString());
                assertEquals(full, pack.getAsJsonObject("result").get("id").getAsString());
                assertEquals(1, pack.getAsJsonObject("result").get("count").getAsInt());
                JsonObject unpack = json("/data/caricraft/recipe/compressed/" + base + "_" + tier + "_unpack.json");
                assertEquals(full, unpack.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString());
                assertEquals(previous, unpack.getAsJsonObject("result").get("id").getAsString());
                assertEquals(9, unpack.getAsJsonObject("result").get("count").getAsInt());
                String key = "block.caricraft." + id;
                assertTrue(es.has(key) && es.get(key).getAsString().endsWith(" " + Compression.roman(tier)), key);
                assertTrue(en.has(key) && en.get(key).getAsString().endsWith(" " + Compression.roman(tier)), key);
                assertTrue(tagged.contains(full), full);
            }
        }
        assertEquals(Compression.BASES.size() * Compression.TIERS, tagged.size(), "la etiqueta no tiene bloques de más");
        for (int tier = 1; tier <= Compression.TIERS; tier++) {
            assertNotNull(CompressedResourcesTest.class.getResource("/assets/caricraft/textures/block/compressed_overlay_" + tier + ".png"));
        }
    }

    @Test
    void toolTagsCoverEveryBlock() throws Exception {
        Set<String> tools = new HashSet<>();
        json("/data/caricraft/tags/block/compressed/pickaxe.json").getAsJsonArray("values").forEach(v -> tools.add(v.getAsString()));
        json("/data/caricraft/tags/block/compressed/shovel.json").getAsJsonArray("values").forEach(v -> assertTrue(tools.add(v.getAsString())));
        assertEquals(Compression.BASES.size() * Compression.TIERS, tools.size());
        Set<String> vanilla = new HashSet<>();
        json("/data/minecraft/tags/block/mineable/pickaxe.json").getAsJsonArray("values").forEach(v -> vanilla.add(v.getAsString()));
        json("/data/minecraft/tags/block/mineable/shovel.json").getAsJsonArray("values").forEach(v -> vanilla.add(v.getAsString()));
        assertTrue(vanilla.contains("#caricraft:compressed/pickaxe"));
        assertTrue(vanilla.contains("#caricraft:compressed/shovel"));
    }
}
