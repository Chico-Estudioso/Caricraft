package com.chicoestudioso.caricraft.server.elite;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.elite.EliteCatalog;
import com.chicoestudioso.caricraft.core.elite.EliteOffer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/** Carga el catálogo de la Tienda Élite y entrega sus artículos (con encantamientos) al jugador. */
public final class EliteGiver {
    private EliteGiver() {
    }

    /** Catálogo de {@code config/caricraft_elite.json} si existe y es válido; si no, el del mod. */
    public static EliteCatalog loadCatalog(MinecraftServer server, Path custom) {
        Predicate<String> itemExists = item -> {
            ResourceLocation id = ResourceLocation.tryParse(item);
            return id != null && BuiltInRegistries.ITEM.containsKey(id);
        };
        Registry<Enchantment> enchantments = server.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Predicate<String> enchantmentExists = ench -> {
            ResourceLocation id = ResourceLocation.tryParse(ench);
            return id != null && enchantments.containsKey(id);
        };
        Predicate<String> potionExists = potion -> {
            ResourceLocation id = ResourceLocation.tryParse(potion);
            return id != null && BuiltInRegistries.POTION.containsKey(id);
        };
        EliteCatalog catalog = null;
        if (Files.exists(custom)) {
            try (Reader reader = Files.newBufferedReader(custom, StandardCharsets.UTF_8)) {
                catalog = EliteCatalog.fromJson(reader, itemExists, enchantmentExists, potionExists);
            } catch (IOException | IllegalArgumentException e) {
                CaricraftMod.LOGGER.error("{} no es válido; se usa la Tienda Élite por defecto.", custom, e);
            }
        }
        if (catalog == null) {
            try (InputStream in = Objects.requireNonNull(EliteGiver.class.getResourceAsStream("/caricraft/default_elite.json"));
                 Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                catalog = EliteCatalog.fromJson(reader, itemExists, enchantmentExists, potionExists);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la Tienda Élite por defecto", e);
            }
        }
        if (!catalog.rejected().isEmpty()) {
            CaricraftMod.LOGGER.warn("Tienda Élite: artículos descartados: {}", catalog.rejected());
        }
        return catalog;
    }

    /** Crea el objeto del artículo con sus encantamientos y lo da al jugador (al suelo si no cabe). */
    public static void give(ServerPlayer player, EliteOffer offer) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(offer.item()));
        Registry<Enchantment> registry = player.server.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        int remaining = offer.count();
        while (remaining > 0) {
            int size = Math.min(remaining, item.getDefaultMaxStackSize());
            ItemStack stack = new ItemStack(item, size);
            if (offer.potion() != null) {
                BuiltInRegistries.POTION.getHolder(ResourceLocation.parse(offer.potion()))
                        .ifPresent(potion -> stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion)));
            }
            if (!offer.enchantments().isEmpty()) {
                EnchantmentHelper.updateEnchantments(stack, mutable -> {
                    for (Map.Entry<String, Integer> e : offer.enchantments().entrySet()) {
                        Optional<Holder.Reference<Enchantment>> holder = registry.getHolder(ResourceLocation.parse(e.getKey()));
                        holder.ifPresent(h -> mutable.set(h, e.getValue()));
                    }
                });
            }
            if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
            remaining -= size;
        }
        player.containerMenu.broadcastChanges();
    }
}
