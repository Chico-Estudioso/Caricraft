package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Lápida de un aldeano de la Compañía: de qué dúo es, quién yace y su nombre. */
public class TombstoneBlockEntity extends BlockEntity {
    private UUID party;
    private UUID companion;
    private String name = "";

    public TombstoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TOMBSTONE, pos, state);
    }

    public UUID party() {
        return party;
    }

    public UUID companion() {
        return companion;
    }

    public String name() {
        return name;
    }

    public void set(UUID party, UUID companion, String name) {
        this.party = party;
        this.companion = companion;
        this.name = name == null ? "" : name;
        setChanged();
    }

    /** Datos para guardar en el objeto (al romperla) y volver a ponerlos al colocarla. */
    public static CompoundTag data(UUID party, UUID companion, String name) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "caricraft:tombstone");
        if (party != null) {
            tag.putUUID("Party", party);
        }
        if (companion != null) {
            tag.putUUID("Companion", companion);
        }
        tag.putString("Name", name == null ? "" : name);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (party != null) {
            tag.putUUID("Party", party);
        }
        if (companion != null) {
            tag.putUUID("Companion", companion);
        }
        tag.putString("Name", name);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        party = tag.hasUUID("Party") ? tag.getUUID("Party") : null;
        companion = tag.hasUUID("Companion") ? tag.getUUID("Companion") : null;
        name = tag.getString("Name");
    }
}
