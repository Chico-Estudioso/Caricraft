package com.chicoestudioso.caricraft.entity;

import com.chicoestudioso.caricraft.CaricraftConstants;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entidades del mod: los compañeros de Caricraft & Compañía. */
public final class ModEntities {
    public static final EntityType<CompanionEntity> COMPANION = EntityType.Builder.<CompanionEntity>of(CompanionEntity::new, MobCategory.CREATURE)
            .sized(0.6F, 1.95F)
            .clientTrackingRange(10)
            .build("companion");

    private ModEntities() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, CaricraftConstants.id("companion"), COMPANION);
        FabricDefaultAttributeRegistry.register(COMPANION, CompanionEntity.createAttributes());
    }
}
