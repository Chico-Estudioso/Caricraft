package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.company.ModMaterials;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Busca en las etiquetas comunes de objetos ({@code c:ingots/platino}, {@code c:ores/uranio}…) los minerales de otros mods y
 * se los pasa a {@link ModMaterials}, que les pone precio. Se hace al arrancar el servidor y cada vez que se recargan los
 * datapacks ({@code /reload}). Los objetos de Minecraft y de Caricraft no cuentan: esos ya tienen sus precios.
 */
public final class ModMaterialScan {
    private ModMaterialScan() {
    }

    public static void register() {
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            CaricraftServer mod = CaricraftServer.get();
            if (!client && mod != null) {
                scan(mod);
            }
        });
    }

    /** Vuelve a buscar los minerales de otros mods. */
    public static void scan(CaricraftServer mod) {
        if (mod == null) {
            return;
        }
        List<ModMaterials.Candidate> found = new ArrayList<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> collect(pair.getFirst(), pair.getSecond(), found));
        mod.core().modMaterials().replace(found);
        int priced = mod.core().modMaterials().valued(mod.core().config().company.modMaterials).size();
        if (priced > 0) {
            CaricraftMod.LOGGER.info("Mercaderes: {} minerales de otros mods con precio estimado.", priced);
        }
    }

    private static void collect(TagKey<Item> tag, HolderSet.Named<Item> items, List<ModMaterials.Candidate> out) {
        ResourceLocation id = tag.location();
        if (!"c".equals(id.getNamespace())) {
            return;
        }
        Optional<ModMaterials.Shape> shape = ModMaterials.shape(id.getPath());
        if (shape.isEmpty()) {
            return;
        }
        for (Holder<Item> holder : items) {
            Optional<ResourceLocation> key = holder.unwrapKey().map(k -> k.location());
            if (key.isEmpty() || "minecraft".equals(key.get().getNamespace()) || com.chicoestudioso.caricraft.CaricraftConstants.MOD_ID.equals(key.get().getNamespace())) {
                continue;
            }
            Rarity rarity = holder.value().components().getOrDefault(DataComponents.RARITY, Rarity.COMMON);
            out.add(new ModMaterials.Candidate(key.get().toString(), shape.get().form(), shape.get().material(), rarity.ordinal()));
        }
    }
}
