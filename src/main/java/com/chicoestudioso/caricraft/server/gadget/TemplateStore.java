package com.chicoestudioso.caricraft.server.gadget;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.gadget.Template;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Plantillas del gadget de copiar y pegar: cada una en su archivo dentro del mundo ({@code caricraft_templates/<id>.nbt}),
 * así el objeto solo lleva el id y el inventario no pesa. Se guardan las últimas usadas en memoria.
 */
public final class TemplateStore {
    private static final int CACHE = 16;
    private static final Map<String, Template> CACHE_MAP = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Template> eldest) {
            return size() > CACHE;
        }
    };

    private TemplateStore() {
    }

    private static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("caricraft_templates");
    }

    /** Id válido: un UUID (así nadie puede pedir un archivo fuera de la carpeta). */
    private static boolean valid(String id) {
        try {
            UUID.fromString(id);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Borra una plantilla que ya no usa ningún gadget (al copiar otra encima o al borrarla). */
    public static void delete(MinecraftServer server, String id) {
        if (id == null || !valid(id)) {
            return;
        }
        synchronized (CACHE_MAP) {
            CACHE_MAP.remove(id);
        }
        try {
            Files.deleteIfExists(dir(server).resolve(id + ".nbt"));
        } catch (IOException e) {
            CaricraftMod.LOGGER.warn("No se pudo borrar la plantilla {}", id, e);
        }
    }

    public static void clearCache() {
        synchronized (CACHE_MAP) {
            CACHE_MAP.clear();
        }
    }

    public static String save(MinecraftServer server, Template template) {
        String id = UUID.randomUUID().toString();
        CompoundTag tag = new CompoundTag();
        tag.putInt("w", template.width());
        tag.putInt("h", template.height());
        tag.putInt("d", template.depth());
        ListTag palette = new ListTag();
        template.palette().forEach(s -> palette.add(StringTag.valueOf(s)));
        tag.put("palette", palette);
        ListTag items = new ListTag();
        template.items().forEach(s -> items.add(StringTag.valueOf(s)));
        tag.put("items", items);
        tag.putIntArray("counts", template.itemCounts().stream().mapToInt(Integer::intValue).toArray());
        int[] blocks = new int[template.blocks().size() * 4];
        for (int i = 0; i < template.blocks().size(); i++) {
            Template.Block b = template.blocks().get(i);
            blocks[i * 4] = b.x();
            blocks[i * 4 + 1] = b.y();
            blocks[i * 4 + 2] = b.z();
            blocks[i * 4 + 3] = b.palette();
        }
        tag.put("blocks", new IntArrayTag(blocks));
        try {
            Files.createDirectories(dir(server));
            NbtIo.writeCompressed(tag, dir(server).resolve(id + ".nbt"));
        } catch (IOException e) {
            CaricraftMod.LOGGER.error("No se pudo guardar la plantilla {}", id, e);
            return "";
        }
        synchronized (CACHE_MAP) {
            CACHE_MAP.put(id, template);
        }
        return id;
    }

    public static Template load(MinecraftServer server, String id) {
        if (id == null || !valid(id)) {
            return null;
        }
        synchronized (CACHE_MAP) {
            Template cached = CACHE_MAP.get(id);
            if (cached != null) {
                return cached;
            }
        }
        Path file = dir(server).resolve(id + ".nbt");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            List<String> palette = new ArrayList<>();
            ListTag p = tag.getList("palette", Tag.TAG_STRING);
            for (int i = 0; i < p.size(); i++) {
                palette.add(p.getString(i));
            }
            List<String> items = new ArrayList<>();
            ListTag it = tag.getList("items", Tag.TAG_STRING);
            for (int i = 0; i < it.size(); i++) {
                items.add(it.getString(i));
            }
            List<Integer> counts = new ArrayList<>();
            for (int c : tag.getIntArray("counts")) {
                counts.add(c);
            }
            int[] raw = tag.getIntArray("blocks");
            List<Template.Block> blocks = new ArrayList<>(raw.length / 4);
            for (int i = 0; i + 3 < raw.length; i += 4) {
                blocks.add(new Template.Block(raw[i], raw[i + 1], raw[i + 2], raw[i + 3]));
            }
            Template template = new Template(tag.getInt("w"), tag.getInt("h"), tag.getInt("d"), palette, items, counts, blocks);
            synchronized (CACHE_MAP) {
                CACHE_MAP.put(id, template);
            }
            return template;
        } catch (IOException | RuntimeException e) {
            CaricraftMod.LOGGER.error("No se pudo leer la plantilla {}", id, e);
            return null;
        }
    }
}
